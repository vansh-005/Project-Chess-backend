package com.example.orchestrator.messages;

import com.example.orchestrator.events.GameMoveAnalyzedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class RabbitGameDomainPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    @Value("${rabbitmq.core.exchange}")
    private String exchange;

    public void publishMoveAnalyzed(GameMoveAnalyzedEvent event) {
        String eventId = "move:" + event.getGameId() + ":" + event.getMoveNumber();

        try{
            String payload = objectMapper.writeValueAsString(event);

            EventEnvelope env = new EventEnvelope(
                    eventId,
                    "GAME_MOVE_ANALYZED",
                    "Orchestrator",
                    1,
                    Instant.now(),
                    payload
            );
            rabbitTemplate.convertAndSend(exchange, "game.move", env);
            log.debug("Published GameMoveAnalyzedEvent {}#{}", event.getGameId(), event.getMoveNumber());
        }catch (JsonProcessingException e){
            log.error("Error publishing GameMoveAnalyzedEvent {}#{}", event.getGameId(), event.getMoveNumber());
        }
    }
}
