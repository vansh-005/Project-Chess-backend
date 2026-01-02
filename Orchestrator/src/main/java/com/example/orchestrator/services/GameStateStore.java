package com.example.orchestrator.services;

import com.example.orchestrator.services.classificationModule.model.EvaluatedPosition;
import com.example.orchestrator.services.pgn_parser.GameState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.bhlangonijr.chesslib.Board;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Component
public class GameStateStore {

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    // key patterns
    private static final String KEY_FEN = "game:%s:%s:fen";                // roundId, gameId
    private static final String KEY_LAST = "game:%s:%s:last";              // roundId, gameId
    private static final String KEY_LOCK = "lock:game:%s:%s";              // roundId, gameId
    private static final String KEY_EVALUATED_PER_MOVE = "game:%s:%s:evaluated:%d"; // roundId, gameId, moveIndex (1-based)
    private static final String KEY_ENGINE_LAST = "game:%s:%s:engineLast";  // roundId, gameId
    private static final String KEY_PLAYED_MOVE = "game:%s:%s:move:%d";    // store SAN per move

    public GameStateStore(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public Optional<GameState> load(String roundId, String gameId) {
        String fenKey = String.format(KEY_FEN, roundId, gameId);
        String lastKey = String.format(KEY_LAST, roundId, gameId);

        String fen = redis.opsForValue().get(fenKey);
        String lastStr = redis.opsForValue().get(lastKey);

        if (fen == null || lastStr == null) {
            return Optional.empty();
        }

        int last;
        try {
            last = Integer.parseInt(lastStr);
        } catch (NumberFormatException e) {
            last = 0;
        }

        Board board = new Board();
        board.loadFromFen(fen);

        return Optional.of(new GameState(board, last));
    }

    public void save(String roundId, String gameId, GameState state, Duration ttl) {
        String fenKey = String.format(KEY_FEN, roundId, gameId);
        String lastKey = String.format(KEY_LAST, roundId, gameId);

        redis.opsForValue().set(fenKey, state.getBoard().getFen(), ttl);
        redis.opsForValue().set(lastKey, Integer.toString(state.getMoveCount()), ttl);
    }

    public boolean tryAcquireLock(String roundId, String gameId, Duration ttl) {
        String lockKey = String.format(KEY_LOCK, roundId, gameId);
        Boolean ok = redis.opsForValue().setIfAbsent(lockKey, "1", ttl);
        return Boolean.TRUE.equals(ok);
    }

    public void releaseLock(String roundId, String gameId) {
        String lockKey = String.format(KEY_LOCK, roundId, gameId);
        try {
            redis.delete(lockKey);
        } catch (Exception ignored) { }
    }

    public int readLastProcessed(String roundId, String gameId) {
        String lastKey = String.format(KEY_LAST, roundId, gameId);
        String lastStr = redis.opsForValue().get(lastKey);
        if (lastStr == null) return 0;
        try {
            return Integer.parseInt(lastStr);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /********** per-move evaluated position storage **********/
    public Optional<EvaluatedPosition> readEvaluatedPosition(String roundId, String gameId, int moveIndex) {
        String key = String.format(KEY_EVALUATED_PER_MOVE, roundId, gameId, moveIndex);
        String json = redis.opsForValue().get(key);
        if (json == null) return Optional.empty();
        try {
            var pos = objectMapper.readValue(json, EvaluatedPosition.class);
            return Optional.of(pos);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public void saveEvaluatedPosition(String roundId, String gameId,
                                      EvaluatedPosition pos,
                                      int moveIndex,
                                      Duration ttl) {
        String key = String.format(KEY_EVALUATED_PER_MOVE, roundId, gameId, moveIndex);
        try {
            String json = objectMapper.writeValueAsString(pos);
            redis.opsForValue().set(key, json, ttl);
        } catch (Exception e) {
            // optionally log
        }
    }

    /********** played SAN storage (lightweight) **********/
    public void savePlayedMoveSan(String roundId, String gameId, int moveIndex, String san, Duration ttl) {
        String key = String.format(KEY_PLAYED_MOVE, roundId, gameId, moveIndex);
        try {
            redis.opsForValue().set(key, san == null ? "" : san, ttl);
        } catch (Exception ignored) {}
    }

    public Optional<String> readPlayedMoveSan(String roundId, String gameId, int moveIndex) {
        String key = String.format(KEY_PLAYED_MOVE, roundId, gameId, moveIndex);
        String s = redis.opsForValue().get(key);
        return Optional.ofNullable(s);
    }

    /********** engineLast marker **********/
    public int readEngineLast(String roundId, String gameId) {
        String key = String.format(KEY_ENGINE_LAST, roundId, gameId);
        String s = redis.opsForValue().get(key);
        if (s == null) return 0;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public void setEngineLast(String roundId, String gameId, int last, Duration ttl) {
        String key = String.format(KEY_ENGINE_LAST, roundId, gameId);
        redis.opsForValue().set(key, Integer.toString(last), ttl);
    }
}
