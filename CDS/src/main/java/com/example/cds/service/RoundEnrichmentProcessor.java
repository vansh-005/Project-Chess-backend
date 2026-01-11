package com.example.cds.service;

import com.example.cds.DTOs.GameDto;
import com.example.cds.DTOs.LichessRoundBroadcastResponse;
import com.example.cds.DTOs.RoundStartDto;
import com.example.cds.entities.*;
import com.example.cds.enums.ResultOfGame;
import com.example.cds.enums.State;
import com.example.cds.enums.Status;
import com.example.cds.repositories.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoundEnrichmentProcessor {
    private final GameRepository gameRepository;
    private final RoundRepository roundRepository;
    private final PlayerRepository playerRepository;
    private final RoundEnrichmentJobRepository jobRepository;

    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxRepository;
    private final EnrichmentPersistenceService enrichmentPersistenceService;

    @Transactional
    protected void persistAndEmitJob(LichessRoundBroadcastResponse response, RoundEnrichmentJob job) {
        Round round = enrichmentPersistenceService.persistRoundIfAbsent(response);

        // save games to game repository
        for (GameDto gameDto : response.getGames()) {
            persistGameIfAbsent(round, gameDto);
        }

        // create outbox event: ROUND_STARTED
        RoundStartDto e = new RoundStartDto(
                job.getRoundId(),
                response.getTour().getId()
        );

        OutboxEvent out = new OutboxEvent();
        out.setId(UUID.randomUUID().toString());
        out.setEventType("ROUND_STARTED");
        try {
            out.setPayload(objectMapper.writeValueAsString(e));
        } catch (JsonProcessingException ex) {
            log.error("Error serializing outbox (round_start) event", ex);
        }
        out.setPending(true);
        out.setStatus("PENDING");
        out.setAttempts(0);
        out.setCreatedAt(Instant.now());
        out.setAvailableAt(Instant.now());

        outboxRepository.save(out);


        job.setStatus(Status.COMPLETED);
        jobRepository.save(job);

        log.info("Round enrichment completed for round {}", job.getRoundId());

    }


    private void persistGameIfAbsent(Round round, GameDto gameDto) {

        try {
            String gameUrl = "https://lichess.org/" + gameDto.getId();

            Player white = resolvePlayer(gameDto.getPlayers().get(0));
            Player black = resolvePlayer(gameDto.getPlayers().get(1));

            Game game = new Game();
            game.setRound(round);
            game.setLichessGameUrl(gameUrl);
            game.setWhitePlayer(white);
            game.setBlackPlayer(black);
            game.setWhiteRating(white.getFideRating()); // may be null
            game.setBlackRating(black.getFideRating()); // may be null
            game.setWhiteTitle(gameDto.getPlayers().get(0).getTitle());
            game.setBlackTitle(gameDto.getPlayers().get(1).getTitle());
            game.setState(State.LIVE);
            game.setResult(ResultOfGame.YET_TO_START);

            gameRepository.save(game);
        }catch (DataIntegrityViolationException e){
            log.info("Already saved game {}", gameDto.getId());
        }
    }
    private Player resolvePlayer(GameDto.PlayerDto dto) {

        String fideId = dto.getFideId() != null
                ? String.valueOf(dto.getFideId())
                : null;

        // 1. Try FIDE ID if present
        if (fideId != null) {
            return playerRepository.findByFideId(fideId)
                    .orElseGet(() -> createPlayer(dto, fideId));
        }

        // 2️. Fallback: lichess player name
        if (dto.getName() != null) {
            return playerRepository.findByLichessPlayerName(dto.getName())
                    .orElseGet(() -> createPlayer(dto, null));
        }

        // 3️. Absolute fallback
        return createPlayer(dto, null);
    }

    private Player createPlayer(GameDto.PlayerDto dto, String fideId) {
        // TODO: fix this part players are not being saved in repo
        Player p = new Player();

        p.setFirstName(dto.getName());
        p.setLichessPlayerName(dto.getName());

        p.setFideId(fideId);                  // may be null
        p.setFideRating(dto.getRating());     // may be null
        p.setFideTitle(dto.getTitle());       // may be null

        try {
            return playerRepository.save(p);
        } catch (DataIntegrityViolationException e) {
            // race-safe retry
            if (fideId != null) {
                return playerRepository.findByFideId(fideId).orElseThrow();
            }
            return playerRepository.findByLichessPlayerName(dto.getName()).orElseThrow();
        }
    }
}
