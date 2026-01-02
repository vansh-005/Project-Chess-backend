package com.example.orchestrator.redis;

public final class RedisKeys {
    private RedisKeys() {}


    public static String idempKey(String gameId, int moveIndex) {
        return "idemp:game:" + gameId + ":move:" + moveIndex;
    }


    public static String lastSeenKey(String gameId) {
        return "game:" + gameId + ":lastSeenMove";
    }


    public static String lastClassifiedKey(String gameId) {
        return "game:" + gameId + ":lastClassifiedMove";
    }


    public static String hasPendingKey(String gameId) {
        return "game:" + gameId + ":hasPendingWork";
    }


    public static String lockKey(String gameId) {
        return "lock:game:" + gameId;
    }

    public static String engineEvalKey(String gameId, int moveIndex) {
        return "engine:" + gameId + ":move:" + moveIndex;
    }

    // TODO: Add roundId, tournamentId and playerId keys

    public static String fenKey(String gameId, int moveIndex) {
        return "game:" + gameId + ":fen:" + moveIndex;
    }
}



