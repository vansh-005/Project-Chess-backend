package com.example.orchestrator.services;

import com.example.orchestrator.DTO.LichessPlayer;
import com.example.orchestrator.DTO.PollingInstruction;
import com.example.orchestrator.DTO.RoundAndTourMetadata;
import com.example.orchestrator.DTO.RoundContext;
import com.example.orchestrator.events.*;
import com.example.orchestrator.lichess.LichessPlayerClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoundScheduling {

    private final Logger log = LoggerFactory.getLogger(RoundScheduling.class);

    private final StringRedisTemplate redisTemplate;
    private final LichessPlayerClient lichessClient;
    private final ApplicationEventPublisher publisher; // publish PollingInstructionsEvent

    private final AtomicBoolean schedulingInProgress = new AtomicBoolean(false);
    private final int isFideWeight = 10000;
    private final int averageEloWeight = 1;
    private final long BASE_PRIORITY = 1000L;
    private final Executor priorityFetchExecutor;

    // authoritative scheduling state (scheduler is single logical writer)
    private final ConcurrentHashMap<String, RoundContext> roundContexts = new ConcurrentHashMap<>();


    @Value("${lichess.streaming.pool-size}")
    private int maxStreamingRounds;

    @Async
    @EventListener
    public void scheduleIncomingRounds(OngoingRoundsSnapshotEvent event) {
        recalculatePriorities(event.rounds());
    }

    private void recalculatePriorities(List<RoundAndTourMetadata> newRounds) {
        if (newRounds == null || newRounds.isEmpty()) return;
        if (!schedulingInProgress.compareAndSet(false, true)) return;

        try {
            final List<RoundAndTourMetadata> snapshot = List.copyOf(newRounds);

            // Phase 1: compute priorities
            Map<String, Long> computedPriorities = new HashMap<>(snapshot.size());
            for (RoundAndTourMetadata r : snapshot) {
                computedPriorities.put(r.roundId(), getPriorityOfRound(r));
            }

            // Phase 2: apply to authoritative map
            for (Map.Entry<String, Long> e : computedPriorities.entrySet()) {
                roundContexts.compute(e.getKey(), (id, existing) -> {
                    if (existing == null) {
                        return new RoundContext(id, 30_000L, true, Instant.EPOCH, e.getValue());
                    } else {
                        existing.setPriority(e.getValue());
                        return existing;
                    }
                });
            }

            // Phase 3: remove contexts for inactive rounds
            Set<String> activeIds = computedPriorities.keySet();
            roundContexts.keySet().removeIf(id -> !activeIds.contains(id));

            // Phase 4: publish PollingInstructionsEvent
            List<PollingInstruction> instructions = roundContexts.values().stream()
                    .map(ctx -> new PollingInstruction(
                            ctx.getRoundId(),
                            ctx.getPollIntervalMs(),
                            ctx.isShouldPoll()
                    ))
                    .collect(Collectors.toList());

            publisher.publishEvent(new PollingInstructionsEvent(instructions));

            // TODO: Publish top N rounds to streaming

            List<String> topN = roundContexts.values().stream()
                    .sorted(Comparator.comparingLong(RoundContext::getPriority).reversed())
                    .limit(maxStreamingRounds)
                    .map(RoundContext::getRoundId)
                    .toList();
//            publisher.publishEvent(new StreamingInstructionsEvent(topN));

        } finally {
            schedulingInProgress.set(false);
        }
    }

    private Long getPriorityOfRound(RoundAndTourMetadata round) {
        String priorityKey = "tour:" + round.tourId() + ":priority";
        String cachedPriority = redisTemplate.opsForValue().get(priorityKey);
        if (cachedPriority != null) {
            try { return Long.parseLong(cachedPriority); } catch (NumberFormatException ignored) {}
        }
        triggerPriorityFetch(round);
        return BASE_PRIORITY;
    }

    private void triggerPriorityFetch(RoundAndTourMetadata round) {
        String lockKey = "tour:" + round.tourId() + ":fetch_lock";
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofMinutes(10));
        if (Boolean.FALSE.equals(acquired)) return;
        CompletableFuture.runAsync(() -> fetchAndCachePriority(round), priorityFetchExecutor);
    }

    private void fetchAndCachePriority(RoundAndTourMetadata round) {
        String lockKey = "tour:" + round.tourId() + ":fetch_lock";
        try {
            List<LichessPlayer> players = lichessClient.getTournamentPlayers(round.tourId());
            int sumElo = 0, count = 0;
            boolean isFide = false;
            for (LichessPlayer p : players) {
                if (p.rating() != null) { sumElo += p.rating(); count++; }
                if (p.fideId() != null) isFide = true;
            }
            long avgElo = (count == 0) ? BASE_PRIORITY : sumElo / count;
            long priority = (isFide ? isFideWeight : 0) + avgElo * averageEloWeight;

            redisTemplate.opsForValue().set("tour:" + round.tourId() + ":avgElo", String.valueOf(avgElo));
            redisTemplate.opsForValue().set("tour:" + round.tourId() + ":isFide", String.valueOf(isFide));
            redisTemplate.opsForValue().set("tour:" + round.tourId() + ":priority", String.valueOf(priority));
        } catch (Exception e) {
            log.warn("Failed to fetch priority for tour {}", round.tourId(), e);
        } finally {
            try { redisTemplate.delete(lockKey); } catch (Exception ignored) {}
        }
    }

    // --- events from poller (decoupled) ---------------------------------------------------
    @EventListener
    public void handleRateLimit(PollerRateLimitEvent evt) {
        String roundId = evt.roundId();
        Instant retryAfter = evt.retryAfter();
        RoundContext ctx = roundContexts.get(roundId);
        if (ctx != null) {
            ctx.setBackoffUntil(retryAfter);
            ctx.setPollIntervalMs(Math.max(5_000L, ctx.getPollIntervalMs() * 2));
        }

        // republish instructions to reflect backoff
        List<PollingInstruction> instructions = roundContexts.values().stream()
                .map(curCtx -> new PollingInstruction(
                        curCtx.getRoundId(),
                        curCtx.getPollIntervalMs(),
                        curCtx.isShouldPoll()
                ))
                .collect(Collectors.toList());

        publisher.publishEvent(new PollingInstructionsEvent(instructions));
    }

    @EventListener
    public void handlePollFailure(PollerFailureEvent evt) {
        log.warn("Poll failure reported for round {}: {}", evt.roundId(), evt.message());
        // optionally implement heuristics on failures
    }
}
