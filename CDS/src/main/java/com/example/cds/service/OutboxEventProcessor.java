package com.example.cds.service;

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
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxEventProcessor {

    private final SimpMessagingTemplate messagingTemplate;
    private final GameRepository gameRepository;
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxRepository;


    @Transactional
    public Boolean processEvent(OutboxEvent e) throws Exception {
        String type = e.getEventType();
        String payload = e.getPayload();

        switch (type) {
            case "GAME_MOVE_PERSISTED": {
                GameMoveAnalyzedEvent moveEvent = objectMapper.readValue(payload, GameMoveAnalyzedEvent.class);
                // find game → round → tournament
                Optional<Game> gOpt = gameRepository.findByLichessGameUrl("https://lichess.org/" + moveEvent.getGameId());
                if (gOpt.isEmpty()) {
                    log.warn("Game not found for move event: {}", moveEvent.getGameId());
                    // marking false for retry
                    return false;
                }
                Game game = gOpt.get();
                // TODO: figure out another way to get tournament id so that we dont game all together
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
                log.info("ws/Game moved tournament: {}", tournamentLichessId);
                messagingTemplate.convertAndSend("/topic/tournament." + tournamentLichessId, ws);
                break;
            }
            case "ROUND_STARTED": {
                log.info("ws/Sending round started");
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
    public void markSent(OutboxEvent e) {
        e.setStatus("SENT");
        e.setPending(false);
        outboxRepository.save(e);
    }

    @Transactional
    public void handleFailure(OutboxEvent e, Exception ex) {
        log.warn("Temporarily failed to dispatch outbox event {}: {}", e.getId(), ex.getMessage(), ex);
        e.setAvailableAt(Instant.now().plusSeconds(e.getAttempts()*2));
        e.setAttempts(e.getAttempts() + 1);
        if (e.getAttempts() >= 20) {
            e.setStatus("FAILED");
            e.setPending(false);
            log.error("Permanently failed to dispatch outbox event {}: {}", e.getId(), ex.getMessage(), ex);
        }
        outboxRepository.save(e);
    }
}
