package com.example.cds.messages;


import com.example.cds.messages.events.EventEnvelope;
import com.example.cds.messages.events.GameMoveAnalyzedEvent;
import com.example.cds.service.GameService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class GameEventConsumer {
    private final ObjectMapper objectMapper;
    private final GameService gameService;

    @RabbitListener(queues = "cds.game.events")
    public void onGameEvent(EventEnvelope eventEnvelope) {
        if (!"GAME_MOVE_ANALYZED".equals(eventEnvelope.eventType())) {
            log.info("Event mismatch!");
            return;
        }
        log.info("Received GAME_MOVE_ANALYZED event");
        try {

            GameMoveAnalyzedEvent event = objectMapper.readValue(eventEnvelope.payload(), GameMoveAnalyzedEvent.class);
            gameService.handleGameMoveAnalyzed(eventEnvelope.eventId(), event);
        }
        catch (Exception e) {
            log.error("Cannot deserialize GameMoveAnalyzedEvent", e);
        }
    }
}
