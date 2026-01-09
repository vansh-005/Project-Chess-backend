package com.example.cds.workers;

import com.example.cds.DTOs.RoundStartDto;
import com.example.cds.DTOs.WsGameMoveDto;
import com.example.cds.entities.Game;
import com.example.cds.entities.OutboxEvent;
import com.example.cds.messages.events.GameMoveAnalyzedEvent;
import com.example.cds.repositories.GameRepository;
import com.example.cds.repositories.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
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
    private final SimpMessagingTemplate messagingTemplate;
    private final GameRepository gameRepository;
    private final ObjectMapper objectMapper;

    private final int BATCH = 10;

    @Scheduled(fixedDelay = 1000) // tune to your needs
    public void pollOutbox() {
        List<OutboxEvent> events = outboxRepository.findByStatus("PENDING", PageRequest.of(0, BATCH));
        for (OutboxEvent e : events) {
            try {
                if(processEvent(e).equals(false)) continue;
                markSent(e);
            } catch (Exception ex) {
                handleFailure(e, ex);
            }
        }
    }
    @Transactional
    protected Boolean processEvent(OutboxEvent e) throws Exception {
        String type = e.getEventType();
        String payload = e.getPayload();

        switch (type) {
            case "GAME_MOVE_PERSISTED": {
                GameMoveAnalyzedEvent moveEvent = objectMapper.readValue(payload, GameMoveAnalyzedEvent.class);
                // find game → round → tournament
                Optional<Game> gOpt = gameRepository.findByLichessGameUrl("https://lichess.org/" + moveEvent.getGameId());
                if (gOpt.isEmpty()) {
                    log.warn("Game not found for move event: {}", moveEvent.getGameId());
                    return true;
                }
                Game game = gOpt.get();
                // TODO: is this even safe?
                String tournamentLichessId = game.getRound().getTournament().getLichessId();

                // craft WS payload (you can reuse moveEvent or build specific DTO)
                WsGameMoveDto ws = new WsGameMoveDto(
                        moveEvent.getGameId(),
                        game.getRound().getLichessId(),
                        moveEvent.getMoveNumber(),
                        moveEvent.getSan(),
                        moveEvent.getUci(),
                        moveEvent.getFenAfter(),
                        moveEvent.getEvalCp(),
                        moveEvent.getClassification() != null ? moveEvent.getClassification().name() : null,
                        moveEvent.getOccurredAt()
                );

                messagingTemplate.convertAndSend("/topic/tournament." + tournamentLichessId, ws);
                break;
            }
            case "ROUND_STARTED": {
                RoundStartDto rs = objectMapper.readValue(payload, RoundStartDto.class);
                messagingTemplate.convertAndSend("/topic/tournament." + rs.tournamentId(), rs);
                break;
            }
            default:
                return false;
        }
        return true;
    }

    @Transactional
    protected void markSent(OutboxEvent e) {
        e.setStatus("SENT");
        e.setPending(false);
//        e.setSentAt(Instant.now());
        outboxRepository.save(e);
    }

    @Transactional
    protected void handleFailure(OutboxEvent e, Exception ex) {
        log.error("Failed to dispatch outbox event {}: {}", e.getId(), ex.getMessage(), ex);
        e.setAttempts(e.getAttempts() + 1);
        if (e.getAttempts() >= 5) {
            e.setStatus("FAILED");
            e.setPending(false);
        }
        outboxRepository.save(e);
    }
}


