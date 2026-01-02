package com.example.orchestrator.messages;

import com.example.orchestrator.events.RoundStartEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@Slf4j
// TODO: fjf
@RequiredArgsConstructor
public class RabbitRoundDomainPublisher implements RoundDomainPublisher {

    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.core.exchange}")
    private String exchangeName;

    @Override
    public void publishRoundStarted(RoundStartEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            EventEnvelope eventEnvelope = new EventEnvelope(
                    "round-started:" + event.roundId(),
                    "ROUND_STARTED_EVENT",
                    "Orchestrator",
                    1,
                    Instant.now(),
                    payload
            );
            rabbitTemplate.convertAndSend(exchangeName, "round.start" ,eventEnvelope);
        }catch (Exception e){
            log.error("Failed to publish RoundStartEvent for roundId={}", event.roundId(), e);
        }

    }
}