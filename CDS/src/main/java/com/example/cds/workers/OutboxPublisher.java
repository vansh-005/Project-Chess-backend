package com.example.cds.workers;

import com.example.cds.DTOs.RoundStartDto;
import com.example.cds.DTOs.WsGameMoveDto;
import com.example.cds.entities.Game;
import com.example.cds.entities.OutboxEvent;
import com.example.cds.messages.events.GameMoveAnalyzedEvent;
import com.example.cds.repositories.GameRepository;
import com.example.cds.repositories.OutboxEventRepository;
import com.example.cds.service.OutboxEventProcessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxEventRepository outboxRepository;
    private final OutboxEventProcessor outboxEventProcessor;

    private final int BATCH = 10;

    @Scheduled(fixedDelay = 1000)
    public void pollOutbox() {
        List<OutboxEvent> events = outboxRepository.claimNextBatch(BATCH);
        for (OutboxEvent e : events) {
            try {
                if(outboxEventProcessor.processEvent(e).equals(false)) continue;
                outboxEventProcessor.markSent(e);
            } catch (Exception ex) {
                outboxEventProcessor.handleFailure(e, ex);
            }
        }
    }
}


