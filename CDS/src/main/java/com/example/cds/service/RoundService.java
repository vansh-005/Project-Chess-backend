package com.example.cds.service;

import com.example.cds.entities.Game;
import com.example.cds.entities.ProcessedEvents;
import com.example.cds.entities.Round;
import com.example.cds.entities.RoundEnrichmentJob;
import com.example.cds.enums.State;
import com.example.cds.messages.events.RoundStartedEvent;
import com.example.cds.repositories.GameRepository;
import com.example.cds.repositories.ProcessedEventsRepository;
import com.example.cds.repositories.RoundEnrichmentJobRepository;
import com.example.cds.repositories.RoundRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class RoundService {

    private final RoundRepository roundRepository;
    private final GameRepository gameRepository;
    private final ProcessedEventsRepository processedEventsRepository;
    private final RoundEnrichmentJobRepository jobRepository;

    public Round getRound(Long roundId) {
        return roundRepository.findById(roundId)
                .orElseThrow(() -> new RuntimeException("Round not found"));
    }

    public Page<Round> getLiveRounds(Pageable pageable) {
        return roundRepository.findByStateIn(
                List.of(State.LIVE),
                pageable
        );
    }

    public Page<Game> getRoundGames(Long roundId, Pageable pageable) {
        return gameRepository.findByRoundId(roundId, pageable);
    }

    public void handleRoundStarted(String eventId, RoundStartedEvent event){
        boolean firstTime = processedEventsRepository.existsById(eventId);
        if(!firstTime){
            log.info("RoundStartEvent already processed eventId = {}" , eventId);
            return;
        }

        processedEventsRepository.save(new ProcessedEvents(eventId));

        int updated = roundRepository.markLiveIfNotLive(event.roundId());

        if(updated == 0) {
            log.info("Round {} already LIVE or does not exist", event.roundId());
        }

        // enqueue in job repo
        try {
            jobRepository.save(new RoundEnrichmentJob(event.roundId()));
        } catch (DataIntegrityViolationException e) {
            log.info("Enrichment job already exists for round {}", event.roundId());
        }
    }
}
