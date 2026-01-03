package com.example.cds.messages;


import com.example.cds.messages.events.EventEnvelope;
import com.example.cds.messages.events.RoundStartedEvent;
import com.example.cds.service.RoundService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class RoundEventConsumer {

    private final ObjectMapper objectMapper;
    private final RoundService roundService;

    @RabbitListener(queues = "cds.round.events")
    public void onRoundEvent(EventEnvelope eventEnvelope) {
        if(!"ROUND_STARTED_EVENT".equals(eventEnvelope.eventType())){
            log.info("Event mismatch!");
            return;
        }
        log.info("Received RoundStartedEvent");

        try {
            RoundStartedEvent event = objectMapper.readValue(eventEnvelope.payload(), RoundStartedEvent.class);
            roundService.handleRoundStarted(eventEnvelope.eventId(), event);
        }
        catch (Exception e) {
            log.error("Cannot deserialize RoundStartedEvent", e);
        }

    }
}
