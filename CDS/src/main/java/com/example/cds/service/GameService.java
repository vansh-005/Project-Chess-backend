package com.example.cds.service;

import com.example.cds.DTOs.GameStatusResponse;
import com.example.cds.entities.*;
import com.example.cds.messages.events.GameMoveAnalyzedEvent;
import com.example.cds.repositories.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class GameService {

    private final GameRepository gameRepository;
    private final ProcessedEventsRepository processedEventsRepository;
    private final MoveRepository moveRepository;
    private final MoveAnalysisRepository moveAnalysisRepository;
    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public Game getGame(Long gameId) {
        return gameRepository.findById(gameId)
                .orElseThrow(() -> new RuntimeException("Game not found"));
    }

    public GameReport getGameReport(Long gameId) {
        Game game = getGame(gameId);
        return game.getGameReport();
    }

    public GameStatusResponse getGameStatus(Long gameId) {
        Game game = getGame(gameId);
        return new GameStatusResponse(
                game.getId(),
                game.getState(),
                game.getResult()
        );
    }

//    @Transactional
    public void handleGameMoveAnalyzed(String envelopeEventId, GameMoveAnalyzedEvent event){
        try {
            processedEventsRepository.save(new ProcessedEvents(envelopeEventId));
        } catch (DataIntegrityViolationException ex) {
            // Already processed
            log.info("Event already processed: {}", envelopeEventId);
            return;
        }

        // optionally also short-circuit if move already present
//        Long gameIdLong;
//        try {
//            gameIdLong = Long.valueOf(event.getGameId()); // adjust if your gameId is not numeric
//        } catch (Exception ex) {
//            // if gameId is not numeric you should map accordingly (maybe use UUID string)
//            gameIdLong = null;
//        }
//
//        // If you have numeric game ids and you want idempotent insert check:
//        if (gameIdLong != null) {
//            if (moveRepository.existsByGameIdAndMoveNumber(gameIdLong, event.getMoveNumber())) {
//                log.info("Move already exists for game={} move={}", event.getGameId(), event.getMoveNumber());
//                return;
//            }
//        }
        // 2) insert move
            Move move = new Move();
            move.setGameId(event.getGameId());
            move.setMoveNumber(event.getMoveNumber());
            move.setUci(event.getUci());
            move.setSan(event.getSan());
            move.setFenAfter(event.getFenAfter());
            // set color if you derive it (moveNumber%2)
            move.setCreatedAt(Instant.now());
            Move savedMove = moveRepository.save(move);

        // 3) insert move_analysis
        MoveAnalysis ma = new MoveAnalysis();
        ma.setMove(savedMove);
        ma.setGameId(event.getGameId());
        ma.setEvalCp(event.getEvalCp());
        ma.setEvalMate(event.getEvalMate());
        ma.setDepth(event.getDepth());
        ma.setClassification(event.getClassification() == null ? null : event.getClassification().name());
        ma.setEngineName(event.getEngineName());
        ma.setEngineVersion(event.getEngineVersion());
        ma.setAnalyzedAt(event.getOccurredAt() == null ? Instant.now() : event.getOccurredAt());
        moveAnalysisRepository.save(ma);


        // 4) create outbox event (payload could be the same event or a new NotificationEvent)
        OutboxEvent out = new OutboxEvent();
        out.setId(envelopeEventId); // reuse incoming event id to be idempotent downstream
        out.setEventType("GAME_MOVE_PERSISTED");
        try {
            out.setPayload(objectMapper.writeValueAsString(event)); // or craft a different payload
        } catch (Exception e) {
            out.setPayload("{}");
        }
        out.setPending(true);
        out.setStatus("PENDING");
        out.setAttempts(0);
        out.setCreatedAt(Instant.now());
        out.setAvailableAt(Instant.now());
        outboxRepository.save(out);

        log.info("Processed GameMoveAnalyzed event {} for game={}, move={}", envelopeEventId, event.getGameId(), event.getMoveNumber());

        // TODO: Make a outbox worker for this
    }
}
