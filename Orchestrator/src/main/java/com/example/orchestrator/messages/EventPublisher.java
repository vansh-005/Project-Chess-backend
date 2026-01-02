package com.example.orchestrator.messages;


import com.example.orchestrator.enums.NotificationType;
import com.example.orchestrator.enums.TargetType;
import com.example.orchestrator.events.MoveClassifiedEvent;
import com.example.orchestrator.events.MoveData;
import com.example.orchestrator.events.NotificationEvent;
import com.example.orchestrator.events.TargetRef;
import com.example.orchestrator.services.classificationModule.classification.Classification;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class EventPublisher {
    private final RabbitTemplate rabbitTemplate;
    private final RedisTemplate<String, String> redisTemplate;

    private final ObjectMapper objectMapper;

    @Value("${rabbitmq.notification.exchange}")
    private String exchangeName;

    @EventListener
    public void onMoveClassification(MoveClassifiedEvent event){
        String roundId = redisTemplate.opsForValue().get("game:" + event.gameId() + ":round");
        String tournamentId = redisTemplate.opsForValue().get("round:" + roundId + ":tournament");
        String whitePlayer = redisTemplate.opsForValue().get("whitePlayer:" + event.gameId());
        String blackPlayer = redisTemplate.opsForValue().get("blackPlayer:" + event.gameId());
        if (roundId == null || tournamentId == null) {
            log.warn("Missing Redis metadata for game {}", event.gameId());
            return;
        }
        List<TargetRef> targets = new ArrayList<>();

        targets.add( new TargetRef(TargetType.GAME, event.gameId()));
        targets.add( new TargetRef(TargetType.ROUND, roundId));
        targets.add( new TargetRef(TargetType.TOURNAMENT, tournamentId));
        targets.add( new TargetRef(TargetType.PLAYER, whitePlayer));
        targets.add( new TargetRef(TargetType.PLAYER, blackPlayer));

        NotificationEvent notif = new NotificationEvent(
                roundId + ":" + event.gameId() + ":" + event.moveNumber(),
                map(event.classification(), event.moveNumber()),
                targets,
                new MoveData(
                        event.moveNumber(),
                        (event.moveNumber() % 2 == 1) ? whitePlayer : blackPlayer,
                        (event.moveNumber() % 2 == 1) ? "WHITE" : "BLACK",
                        event.evalBefore(),
                        event.evalAfter(),
                        0
                ),
                Instant.now()
        );

        publishAsync(notif);
    }

    @Async("notificationExecutor")
    public void publishAsync(NotificationEvent event) {

        try {
            String payload = objectMapper.writeValueAsString(event);
            try {
                rabbitTemplate.convertAndSend(
                        exchangeName,
                        "NOTIFICATION_EVENT",
                        new EventEnvelope(
                                UUID.randomUUID().toString() + "-notif-event",
                                "NOTIFICATION_EVENT",
                                    "Orchestrator",
                                1,
                                Instant.now(),
                                payload
                        )
                );
            } catch (Exception e) {
                log.warn("Failed to publish notification = {}", event.eventId(), e);
            }
        }
        catch (JsonProcessingException e) {
            log.error("Failed to serialize notification event = {}", event.eventId());
        }
    }

    public static NotificationType map(Classification classification, int moveNumber) {
        if(moveNumber == 1) return NotificationType.GAME_START;
        return switch (classification) {
            case BRILLIANT -> NotificationType.BRILLIANT;

            case GREAT, FORCED, BEST, BOOK ->
                    NotificationType.BEST;

            case EXCELLENT -> NotificationType.EXCELLENT;
            case GOOD -> NotificationType.GOOD;
            case INACCURACY -> NotificationType.INACCURACY;
            case MISTAKE -> NotificationType.MISTAKE;
            case BLUNDER -> NotificationType.BLUNDER;

//            case BOOK ->
//                    null; // no notification for book moves
        };
    }
}


