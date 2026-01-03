package com.example.cds.workers;

import com.example.cds.entities.OutboxEvent;
import com.example.cds.repositories.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

//@Component
//@RequiredArgsConstructor
//@Slf4j
public class OutboxPublisher {
//
//    private final OutboxEventRepository outboxRepository;
//    private final RabbitTemplate rabbitTemplate;
//    private final ObjectMapper objectMapper;
//
//    @Scheduled(fixedDelayString = "2000")
//    public void publishPending() {
//        List<OutboxEvent> pending = outboxRepository.findByStatusAndAvailableAtBefore(
//                "PENDING", Instant.now(), PageRequest.of(0, 20));
//
//        for (OutboxEvent o : pending) {
//            try {
//                // publish envelope as-is, or unmarshal payload depending on consumer
//                rabbitTemplate.convertAndSend("core.exchange", "game.move.published", o.getPayload());
//
//                o.setStatus("SENT");
//                o.setAttempts(o.getAttempts() + 1);
//                outboxRepository.save(o);
//                log.info("Published outbox event {}", o.getEventId());
//            } catch (Exception ex) {
//                o.setAttempts(o.getAttempts() + 1);
//                if (o.getAttempts() >= 5) {
//                    o.setStatus("FAILED");
//                    log.error("Outbox event permanently failed {}", o.getEventId(), ex);
//                } else {
//                    // backoff by setting availableAt a little later
//                    o.setAvailableAt(Instant.now().plusSeconds((long) Math.pow(2, o.getAttempts())));
//                    log.warn("Outbox publish failed {}, will retry (attempt {})", o.getEventId(), o.getAttempts());
//                }
//                outboxRepository.save(o);
//            }
//        }
//    }
}

