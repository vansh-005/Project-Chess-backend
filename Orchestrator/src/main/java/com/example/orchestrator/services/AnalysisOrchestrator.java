    package com.example.orchestrator.services;

    import com.example.orchestrator.engine.EngineClient;
    import com.example.orchestrator.events.GameMoveAnalyzedEvent;
    import com.example.orchestrator.events.MoveClassifiedEvent;
    import com.example.orchestrator.events.PgnEvent;
    import com.example.orchestrator.messages.RabbitGameDomainPublisher;
    import com.example.orchestrator.pgn.PgnHelper;
    import com.example.orchestrator.redis.RedisKeys;
    import com.example.orchestrator.services.classificationModule.ChessAnalyzer;
    import com.example.orchestrator.services.classificationModule.classification.Classification;
    import com.example.orchestrator.services.classificationModule.model.EngineLine;
    import com.example.orchestrator.services.classificationModule.model.EvaluatedPosition;
    import com.example.orchestrator.services.classificationModule.model.Move;
    import com.fasterxml.jackson.core.type.TypeReference;
    import com.fasterxml.jackson.databind.ObjectMapper;
    import lombok.RequiredArgsConstructor;
    import lombok.extern.slf4j.Slf4j;
    import org.springframework.context.ApplicationEventPublisher;
    import org.springframework.context.event.EventListener;
    import org.springframework.scheduling.annotation.Scheduled;
    import org.springframework.stereotype.Component;
    import org.springframework.data.redis.core.StringRedisTemplate;

    import java.time.Duration;
    import java.time.Instant;
    import java.util.*;
    import java.util.concurrent.atomic.AtomicInteger;

    @Component
    @Slf4j
    @RequiredArgsConstructor
    public class AnalysisOrchestrator {

        private static final Duration RAW_PGN_TTL = Duration.ofHours(6);
        private static final Duration ENGINE_EVAL_TTL = Duration.ofHours(1);
        private static final Duration LOCK_TTL = Duration.ofSeconds(20);
        private static final Duration PENDING_TTL = Duration.ofSeconds(30);

        /** Global backpressure */
        private static final String GLOBAL_INFLIGHT_KEY = "engine:global:inflight";
        private static final int MAX_GLOBAL_INFLIGHT = 32;

        private final StringRedisTemplate redis;
        private final EngineClient engineClient;
        private final PgnHelper pgnHelper;
        private final ChessAnalyzer chessAnalyzer;
        private final ObjectMapper objectMapper;
        private final ApplicationEventPublisher publisher;
        private final RabbitGameDomainPublisher rabbitGameDomainPublisher;

        private final String workerId = UUID.randomUUID().toString();

        /* ============================================================
           1) EVENT INGESTION
           ============================================================ */

        @EventListener
        public void onPgnEvent(PgnEvent event) {
            String gameId = event.gameId();
            String rawPgn = event.rawPgn();

            try {
                int moveCount = pgnHelper.countMoves(rawPgn);

                redis.opsForValue().set(RedisKeys.lastSeenKey(gameId), String.valueOf(moveCount));
                redis.opsForValue().set("game:" + gameId + ":rawPgn", rawPgn, RAW_PGN_TTL);
                redis.opsForValue().set(RedisKeys.hasPendingKey(gameId), "1", PENDING_TTL);

                log.info("Received PGN event for gameId={} moves={}", gameId, moveCount);

            } catch (Exception e) {
                log.error("Failed to ingest PGN event for game {}", gameId, e);
            }
        }

        /* ============================================================
           2) SCHEDULER
           ============================================================ */

        @Scheduled(fixedDelayString = "${orchestrator.scan.delay.ms:2000}")
        public void schedulerTick() {
            try {
                Set<String> keys = redis.keys("game:*:hasPendingWork");
                if (keys == null || keys.isEmpty()) return;

                for (String key : keys) {
                    String[] parts = key.split(":");
                    if (parts.length >= 2) {
                        tryProcessGame(parts[1]);
                    }
                }
            } catch (Exception e) {
                log.error("schedulerTick error", e);
            }
        }

        /* ============================================================
           3) PER-GAME PROCESSING
           ============================================================ */

        private void tryProcessGame(String gameId) {
            String lockKey = RedisKeys.lockKey(gameId);

            if (!tryAcquireLock(lockKey, workerId, LOCK_TTL)) {
                return;
            }

            try {
                int lastSeen = intFrom(redis.opsForValue().get(RedisKeys.lastSeenKey(gameId)));
                int lastClassified = intFrom(redis.opsForValue().get(RedisKeys.lastClassifiedKey(gameId)));

                if (lastSeen <= lastClassified) return;

                String rawPgn = redis.opsForValue().get("game:" + gameId + ":rawPgn");
                if (rawPgn == null) return;

                /* -------- Phase A: Ensure engine evals exist -------- */
                for (int move = lastClassified + 1; move <= lastSeen; move++) {
                    String engineKey = RedisKeys.engineEvalKey(gameId, move);
                    String inflightKey = engineKey + ":inflight";

                    if (Boolean.TRUE.equals(redis.hasKey(engineKey))) continue;
                    if (!tryAcquireLock(inflightKey, workerId, Duration.ofSeconds(60))) continue;
                    if (!tryAcquireGlobalPermit()) break;

                    String fen;
                    try {
                        fen = pgnHelper.fenForMove(rawPgn, move);
                    } catch (Exception e) {
                        log.warn("Failed to compute fen for {} move {}: {}", gameId, move, e.getMessage());
                        releaseLock(inflightKey, workerId);
                        releaseGlobalPermit();
                        continue;
                    }

                    int moveIndex = move;
                    engineClient.evaluatePosition(fen, gameId, moveIndex)
                            .whenComplete((evalPos, err) -> {
                                try {
                                    if (err != null || evalPos == null) {
                                        log.warn("Engine failed for {}#{}", gameId, moveIndex);
                                        return;
                                    }

                                    // --- Ensure move field is populated if engine returned topLines only ---
                                    // But engine will return only top lines evalPos.getMove will always be null
                                    try {
                                        if (evalPos.getMove() == null) {
                                            if (evalPos.getTopLines() != null && !evalPos.getTopLines().isEmpty()) {
                                                String uci = evalPos.getTopLines().get(0).getMoveUCI();
                                                if (uci != null && !uci.isBlank()) {
                                                    Move mv = new Move();
                                                    // safe setters - the Move class in model should have these
                                                    try { mv.setUci(uci); } catch (Throwable ignore) {}
                                                    try { mv.setSan(null); } catch (Throwable ignore) {}
                                                    evalPos.setMove(mv);
                                                }
                                            }
                                        }
                                    } catch (Exception ignore) {
                                    }

                                    String json = objectMapper.writeValueAsString(evalPos);
                                    // persist full JSON so classifier has topLines + move
                                    redis.opsForValue().set(engineKey, json, ENGINE_EVAL_TTL);
                                    redis.opsForValue().set(RedisKeys.hasPendingKey(gameId), "1", PENDING_TTL);

                                    log.debug("Persisted engine eval for {}#{} topLines={} moveUci={}",
                                            gameId, moveIndex,
                                            evalPos.getTopLines() == null ? 0 : evalPos.getTopLines().size(),
                                            evalPos.getMove() == null ? null : evalPos.getMove().getUci()
                                    );

                                } catch (Exception ex) {
                                    log.error("Failed to persist engine eval {}#{}", gameId, moveIndex, ex);
                                } finally {
                                    releaseLock(inflightKey, workerId);
                                    releaseGlobalPermit();
                                }
                            });
                }

                /* -------- Phase B: Classification (sequential) -------- */
                int current = lastClassified + 1;

                while (true) {
                    EvaluatedPosition prev =
                            current == 1
                                    ? new EvaluatedPosition("startfen", null, List.of(), "system")
                                    : decode(redis.opsForValue().get(RedisKeys.engineEvalKey(gameId, current - 1)));

                    EvaluatedPosition curr =
                            decode(redis.opsForValue().get(RedisKeys.engineEvalKey(gameId, current)));

                    if (prev == null || curr == null) break;

                    // === Extract played move from PGN (prefer PGN over engine PV) ===
                    String playedUci = null;
                    String playedSan = null;
                    try {
//                        String rawPgn = redis.opsForValue().get("game:" + gameId + ":rawPgn");
//                        if (rawPgn != null) {
                            playedUci = pgnHelper.uciForHalfMove(rawPgn, current);
                            playedSan = pgnHelper.sanForHalfMove(rawPgn, current);
//                        }
                    } catch (Exception e) {
                        log.warn("Failed to extract played move from PGN for {}#{}: {}", gameId, current, e.getMessage());
                    }

                    // If still null, fall back to engine move (PV first move)
                    if ((playedUci == null || playedUci.isBlank()) && curr.getMove() != null) {
                        try {
                            // engine Move may expose getUci() or similar
                            playedUci = curr.getMove().getUci();
                            playedSan = curr.getMove().getSan();
                        } catch (Exception ignore) {}
                    }

                    // set move on curr so classifier sees real played move
                    if (playedUci != null && !playedUci.isBlank()) {
                        Move playedMove = new Move();
                        try { playedMove.setUci(playedUci); } catch (Throwable ignore) {}
                        try { playedMove.setSan(playedSan); } catch (Throwable ignore) {}
                        curr.setMove(playedMove);
                    }

                    // Run classification
                    Classification classification;
                    try {
                        classification = chessAnalyzer.classifyMove(curr, prev);
                        // local in-process notification for other modules (optional)
                        publisher.publishEvent(
                                new MoveClassifiedEvent(
                                        gameId,
                                        current,
                                        classification,
                                        0.0,
                                        0.0
                                )
                        );
                        log.info("Game {} move {} classified: {}", gameId, current, classification);
                    } catch (Exception e) {
                        log.error("Classification failed for {}#{} : {}", gameId, current, e.getMessage(), e);
                        break;
                    }

                    // === Extract numeric metrics defensively from curr ===
                    Double evalCp = extractCp(curr);        // null if mate or missing
                    Integer evalMate = extractMate(curr);   // null if cp or missing
                    Integer depth = extractDepth(curr);     // null if missing
                    String engineName = safeString(curr.getWorker()); // use worker as engineName
                    String engineVersion = null;            // not available in your model right now

                    // Build GameMoveAnalyzedEvent
                    GameMoveAnalyzedEvent moveEvent = new GameMoveAnalyzedEvent(
                            gameId,
                            current,
                            playedUci,
                            playedSan,
                            curr.getFen(),
                            classification,
//                            curr.getTopLines(),   // include for debugging / richer consumers
                            evalCp,
                            evalMate,
                            depth,
                            engineName,
                            engineVersion,
                            Instant.now()
                    );

                    log.info(moveEvent.toString());

                    // Publish to domain exchange — advance lastClassified only on success
                    try {
                        rabbitGameDomainPublisher.publishMoveAnalyzed(moveEvent);
                        redis.opsForValue().set(RedisKeys.lastClassifiedKey(gameId), String.valueOf(current));
                        log.info("Game {} move {} classified and published", gameId, current);
                    } catch (Exception e) {
                        log.error("Failed to publish GameMoveAnalyzedEvent for {}#{}: {}", gameId, current, e.getMessage(), e);
                        // break so we'll retry classification+publish later
                        break;
                    }

                    current++;
                }

            } finally {
                releaseLock(lockKey, workerId);
            }
        }

        /* ============================================================
           4) REDIS SERIALIZATION
           ============================================================ */

        private EvaluatedPosition decode(String payload) {
            if (payload == null) return null;

            payload = payload.trim();
            try {
                // if JSON object or array
                if (payload.startsWith("{") || payload.startsWith("[")) {
                    // try to parse into map first
                    Map<String, Object> map = objectMapper.readValue(payload, new TypeReference<>() {});

                    String fen = Objects.toString(map.get("fen"), "");
                    String worker = Objects.toString(map.get("worker"), "");

                    List<EngineLine> topLines = List.of();
                    if (map.get("topLines") != null) {
                        topLines = objectMapper.convertValue(
                                map.get("topLines"),
                                new TypeReference<List<EngineLine>>() {}
                        );
                    }

                    // try to parse move if engine persisted move object
                    Move mv = null;
                    if (map.get("move") != null) {
                        try {
                            mv = objectMapper.convertValue(map.get("move"), Move.class);
                        } catch (Exception ignored) {}
                    }

                    // fallback: if no move but topLines exist, set move from first topLine's UCI
                    if (mv == null && topLines != null && !topLines.isEmpty()) {
                        String uci = topLines.get(0).getMoveUCI();
                        if (uci != null && !uci.isBlank()) {
                            mv = new Move();
                            try { mv.setUci(uci); } catch (Throwable ignore) {}
                            try { mv.setSan(null); } catch (Throwable ignore) {}
                        }
                    }

                    return new EvaluatedPosition(fen, mv, topLines, worker);
                }
            } catch (Exception e) {
                log.warn("Failed to decode engine JSON payload, falling back to legacy parsing", e);
            }

            // legacy fallback: fen|worker
            String[] parts = payload.split("\\|", 2);
            String fen = parts.length > 0 ? parts[0] : "";
            String worker = parts.length > 1 ? parts[1] : "";

            EvaluatedPosition fallback = new EvaluatedPosition(fen, null, List.of(), worker);
            // try to populate move from fen? not available — leave null
            return fallback;
        }

        /* ============================================================
           5) LOCKS + BACKPRESSURE
           ============================================================ */

        private boolean tryAcquireLock(String key, String owner, Duration ttl) {
            Boolean ok = redis.opsForValue().setIfAbsent(key, owner, ttl);
            return Boolean.TRUE.equals(ok);
        }

        private void releaseLock(String key, String owner) {
            try {
                if (owner.equals(redis.opsForValue().get(key))) {
                    redis.delete(key);
                }
            } catch (Exception ignored) {}
        }

        private boolean tryAcquireGlobalPermit() {
            Long cur = redis.opsForValue().increment(GLOBAL_INFLIGHT_KEY);
            if (cur != null && cur > MAX_GLOBAL_INFLIGHT) {
                redis.opsForValue().decrement(GLOBAL_INFLIGHT_KEY);
                return false;
            }
            return true;
        }

        private void releaseGlobalPermit() {
            redis.opsForValue().decrement(GLOBAL_INFLIGHT_KEY);
        }

        private int intFrom(String s) {
            try { return s == null ? 0 : Integer.parseInt(s); }
            catch (Exception e) { return 0; }
        }

        /* -------------------- helper methods -------------------- */

        private static String safeString(String s) {
            return s == null ? null : s;
        }

        private Double extractCp(EvaluatedPosition pos) {
            if (pos == null) return null;

            // prefer explicit cutoffEvaluation if present
            try {
                if (pos.getCutoffEvaluation() != null && !pos.getCutoffEvaluation().isMate()) {
                    return pos.getCutoffEvaluation().getValue();
                }
            } catch (Exception ignored) {}

            // fallback to topLines[0].evaluation if exists and is cp-like
            try {
                if (pos.getTopLines() != null && !pos.getTopLines().isEmpty()) {
                    EngineLine l = pos.getTopLines().get(0);
                    if (l != null && l.getEvaluation() != null && !l.getEvaluation().isMate()) {
                        return l.getEvaluation().getValue();
                    }
                }
            } catch (Exception ignored) {}

            return null;
        }

        private Integer extractMate(EvaluatedPosition pos) {
            if (pos == null) return null;

            try {
                if (pos.getCutoffEvaluation() != null && pos.getCutoffEvaluation().isMate()) {
                    // value likely represents mate distance; cast defensively
                    return (int)Math.round(pos.getCutoffEvaluation().getValue());
                }
            } catch (Exception ignored) {}

            try {
                if (pos.getTopLines() != null && !pos.getTopLines().isEmpty()) {
                    EngineLine l = pos.getTopLines().get(0);
                    if (l != null && l.getEvaluation() != null && l.getEvaluation().isMate()) {
                        return (int)Math.round(l.getEvaluation().getValue());
                    }
                }
            } catch (Exception ignored) {}

            return null;
        }

        private Integer extractDepth(EvaluatedPosition pos) {
            if (pos == null) return null;
            try {
                if (pos.getTopLines() != null && !pos.getTopLines().isEmpty()) {
                    Integer d = pos.getTopLines().get(0).getDepth();
                    return d;
                }
            } catch (Exception ignored) {}
            return null;
        }
    }
