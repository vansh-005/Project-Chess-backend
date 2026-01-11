package com.example.cds.service;

import com.example.cds.DTOs.LichessRoundBroadcastResponse;
import com.example.cds.entities.Round;
import com.example.cds.entities.Tournament;
import com.example.cds.enums.State;
import com.example.cds.repositories.RoundRepository;
import com.example.cds.repositories.TournamentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class EnrichmentPersistenceService {
    private final TournamentRepository tournamentRepository;
    private final RoundRepository roundRepository;

    @Transactional
    public Tournament persistTournamentIfAbsent(LichessRoundBroadcastResponse response) {
        String tourId = response.getTour().getId();
        return tournamentRepository.findByLichessId(tourId)
                .orElseGet(() -> {
                    Tournament t = new Tournament();
                    t.setLichessId(tourId);
                    t.setName(response.getTour().getName());
                    t.setSlug(response.getTour().getSlug());
                    t.setState(State.LIVE);
                    if (response.getTour().getInfo() != null) {
                        t.setFormat(response.getTour().getInfo().getFormat());
                        t.setTimeControl(response.getTour().getInfo().getTc());
                    }

                    // choose first date from dates for startsAt if present
                    if (response.getTour().getDates() != null && !response.getTour().getDates().isEmpty()) {
                        t.setStartsAt(Instant.ofEpochMilli(response.getTour().getDates().get(0)));
                    }
                    t.setImageUrl(response.getTour().getImage());
                    return safeSaveTournament(t);
                });
    }

    private Tournament safeSaveTournament(Tournament t) {
        try {
            return tournamentRepository.save(t);
        } catch (DataIntegrityViolationException ex) {
            // Another thread/process inserted concurrently -> re-query
            return tournamentRepository.findByLichessId(t.getLichessId())
                    .orElseThrow(() -> ex); // bubble up if unexpected
        }
    }

    @Transactional
    public Round persistRoundIfAbsent(LichessRoundBroadcastResponse response) {
        String roundId = response.getRound().getId();
        // first ensure tournament exists
        Tournament tournament = persistTournamentIfAbsent(response);

        return roundRepository.findByLichessId(roundId)
                .orElseGet(() -> {
                    Round r = new Round();
                    r.setName(response.getRound().getName());
                    r.setLichessId(roundId);
                    r.setLichessUrl(response.getRound().getUrl());
                    // prefer round.startsAt if present, otherwise fall back to tour.dates[0]
                    if (response.getRound().getStartsAt() != null) {
                        r.setStartsAt(Instant.ofEpochMilli(response.getRound().getStartsAt()));
                    } else if (response.getTour().getDates() != null && !response.getTour().getDates().isEmpty()) {
                        r.setStartsAt(Instant.ofEpochMilli(response.getTour().getDates().get(0)));
                    } else {
                        r.setStartsAt(Instant.now());
                    }
                    r.setState(State.LIVE);
                    r.setRated(true);
                    r.setTournament(tournament);
                    try {
                        return roundRepository.save(r);
                    } catch (DataIntegrityViolationException ex) {
                        // concurrent insert -> return existing
                        return roundRepository.findByLichessId(roundId)
                                .orElseThrow(() -> ex);
                    }
                });
    }
}

