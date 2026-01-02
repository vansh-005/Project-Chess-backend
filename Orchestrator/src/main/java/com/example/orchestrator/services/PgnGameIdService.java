package com.example.orchestrator.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


@RequiredArgsConstructor
@Service
@Slf4j
public class PgnGameIdService implements GameIdService {

    private static final Pattern GAME_URL =
            Pattern.compile("\\[GameURL \"https://lichess.org/broadcast/.+/([^/]+)/([^/\"]+)\"\\]");
    private final RedisTemplate<String,String> redisTemplate;
    private static final Pattern WHITE_FIDE =
            Pattern.compile("\\[WhiteFideId \"(\\d+)\"\\]");
    private static final Pattern BLACK_FIDE =
            Pattern.compile("\\[BlackFideId \"(\\d+)\"\\]");
    private static final Pattern WHITE_NAME =
            Pattern.compile("\\[White \"([^\"]+)\"\\]");
    private static final Pattern BLACK_NAME =
            Pattern.compile("\\[Black \"([^\"]+)\"\\]");


    @Override
    public String extractGameId(String pgn) {
        Matcher matcher = GAME_URL.matcher(pgn);

        if (!matcher.find()) {
            throw new IllegalArgumentException("GameURL not found in PGN");
        }

        String roundId = matcher.group(1);
        String gameId  = matcher.group(2);

        String key = "game:" + gameId + ":round";
        try{
            redisTemplate.opsForValue().setIfAbsent(key, roundId);
            savePlayerInfo(gameId,pgn);
        }catch (Exception e){
            log.error("Failed to set round id in Redis", e);
        }



        return gameId;
    }

    private void savePlayerInfo(String gameId,String pgn){

        String white = extract(WHITE_FIDE, pgn);
        String black = extract(BLACK_FIDE, pgn);

        if (white == null) {
            white = normalize(extract(WHITE_NAME, pgn));
        } else {
            white = "fide-" + white;
        }

        if (black == null) {
            black = normalize(extract(BLACK_NAME, pgn));
        } else {
            black = "fide-" + black;
        }

        if (white == null || black == null) {
            log.warn("Unable to save player info for gameId " + gameId);
            return;
        }

        String keyWhite = "whitePlayer:" + gameId;
        String keyBlack = "blackPlayer:" + gameId;

        redisTemplate.opsForValue().setIfAbsent(keyWhite,white);
        redisTemplate.opsForValue().setIfAbsent(keyBlack,black);

    }


    public String extractRoundId(String pgn) {
        Matcher matcher = GAME_URL.matcher(pgn);

        if (!matcher.find()) {
            throw new IllegalArgumentException("GameURL not found in PGN");
        }

        return matcher.group(1);
    }


    private String extract(Pattern pattern, String pgn) {
        Matcher m = pattern.matcher(pgn);
        return m.find() ? m.group(1) : null;
    }

    private String normalize(String s) {
        return s.toLowerCase()
                .trim()
                .replaceAll("[^a-z0-9]+", "_");
    }
}
