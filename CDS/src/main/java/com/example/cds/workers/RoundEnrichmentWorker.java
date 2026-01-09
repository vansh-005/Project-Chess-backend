package com.example.cds.workers;


import com.example.cds.DTOs.GameDto;
import com.example.cds.DTOs.LichessRoundBroadcastResponse;
import com.example.cds.DTOs.RoundStartDto;
import com.example.cds.entities.*;
import com.example.cds.enums.ResultOfGame;
import com.example.cds.enums.State;
import com.example.cds.enums.Status;
import com.example.cds.repositories.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoundEnrichmentWorker {

    private final RoundEnrichmentJobRepository jobRepository;
    private final GameRepository  gameRepository;
    private final RestTemplate restTemplate;
    private final RoundRepository roundRepository;
    private final PlayerRepository playerRepository;
    private final ThreadPoolTaskExecutor roundStartExecutor;
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxRepository;

    private int batchSize = 4;
    @Value("${lichess.base-url}")
    private String baseUrl;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void pollForRoundEnrichment() {
        List<RoundEnrichmentJob> jobs = jobRepository
                .findNextJobs(Status.PENDING.name(), PageRequest.of(0, batchSize));
        for(RoundEnrichmentJob job : jobs) {
            roundStartExecutor.submit(() -> processRoundStart(job));
        }
    }

    @Transactional
    public void processRoundStart(RoundEnrichmentJob job) {
        try{
            String url = baseUrl + "broadcast/-/-/" + job.getRoundId();
            // call lichess using rest template
            LichessRoundBroadcastResponse response =
                    restTemplate.getForObject(url, LichessRoundBroadcastResponse.class);


            if (response == null || response.getGames() == null) {
                throw new IllegalStateException("Empty broadcast response");
            }

            // Why this step? round already marked live:
            Round round = roundRepository
                    .findByLichessId(job.getRoundId())
                    .orElseThrow(() ->
                            new IllegalStateException("Round not found: " + job.getRoundId())
                    );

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
            out.setPayload(objectMapper.writeValueAsString(e));
            out.setPending(true);
            out.setStatus("PENDING");
            out.setAttempts(0);
            out.setCreatedAt(Instant.now());
            out.setAvailableAt(Instant.now());

            outboxRepository.save(out);


            job.setStatus(Status.COMPLETED);
            jobRepository.save(job);

            // TODO: Verify everything working accordingly

            log.info("Round enrichment completed for round {}", job.getRoundId());

        }catch (Exception e){
            handleFailure(job, e);
        }
    }

    private void persistGameIfAbsent(Round round, GameDto gameDto) {

        String gameUrl = "https://lichess.org/" + gameDto.getId();

        if (gameRepository.existsByRoundAndLichessGameUrl(round, gameUrl)) {
            return;
        }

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


    private void handleFailure(RoundEnrichmentJob job, Exception e) {
        job.setAttempts(job.getAttempts() + 1);

        if (job.getAttempts() >= 5) {
            job.setStatus(Status.FAILED);
            log.error("Round enrichment permanently failed for round {}", job.getRoundId(), e);
        } else {
            job.setStatus(Status.PENDING);
            log.warn("Round enrichment retry {} for round {}", job.getAttempts(), job.getRoundId());
        }
        jobRepository.save(job);
    }

}
