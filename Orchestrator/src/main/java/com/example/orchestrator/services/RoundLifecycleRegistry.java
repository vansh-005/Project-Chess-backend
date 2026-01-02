package com.example.orchestrator.services;


import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RoundLifecycleRegistry {
    private static final Logger log = LoggerFactory.getLogger(BroadcastActivityDetector.class);

    private final RedisTemplate<String, String> redisTemplate;

    private static final Duration ROUND_TTL = Duration.ofHours(4);

    @PostConstruct
    public void redisSmokeTest() {
        try {
            redisTemplate.opsForValue().set("redis_test", "ok", Duration.ofSeconds(60));
            log.info("REDIS WRITE SUCCESS");
        } catch (Exception e) {
            log.error("REDIS WRITE FAILED", e);
        }
    }

    public boolean markRoundStartedIfFirstTime(String roundId, String tourId) {
        String key = "round:started:" + roundId;
        // Why was this for again?
        Boolean firstTime = redisTemplate.opsForValue().setIfAbsent(key,"1", ROUND_TTL);

        // Fine:
        try {
            String keyForTournament = "round:" + roundId + ":tournament";
            redisTemplate.opsForValue().setIfAbsent(keyForTournament, tourId, ROUND_TTL);
        }
        catch (Exception e) {
            log.error("Failed to set tournament id in redis ", e);
        }
        return Boolean.TRUE.equals(firstTime);
    }
}
