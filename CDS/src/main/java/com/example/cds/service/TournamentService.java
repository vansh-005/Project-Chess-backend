package com.example.cds.service;
import com.example.cds.DTOs.RoundResponse;
import com.example.cds.DTOs.TournamentResponse;
import com.example.cds.entities.Round;
import com.example.cds.entities.Tournament;
import com.example.cds.enums.State;
import com.example.cds.repositories.RoundRepository;
import com.example.cds.repositories.TournamentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional
public class TournamentService {

    // TODO: Replace tournament id with lichess id


    private final TournamentRepository tournamentRepository;
    private final RoundRepository roundRepository;

    public Page<TournamentResponse> getTournaments(
            List<State> states,
            Pageable pageable
    ) {
        return tournamentRepository
                .findByStateIn(states, pageable)
                .map(this::toTournamentResponse);
    }

    public TournamentResponse getTournament(String id) {
        Tournament t = tournamentRepository.findByLichessId(id)
                .orElseThrow(() -> new RuntimeException("Tournament not found"));
        return toTournamentResponse(t);
    }

    public List<RoundResponse> getTournamentRounds(String tournamentId) {
        Tournament t = tournamentRepository.findByLichessId(tournamentId)
                .orElseThrow(() -> new RuntimeException("Tournament not found"));
        return roundRepository.findByTournamentId(t.getId())
                .stream()
                .map(this::toRoundResponse)
                .toList();
    }

    public RoundResponse getNextRound() {
        Tournament t = tournamentRepository.findAll().stream()
                .filter(tr -> tr.getNextRound() != null)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("No next round"));

        return toRoundResponse(t.getNextRound());
    }

    // --------- MAPPERS (manual for now) ---------

    private TournamentResponse toTournamentResponse(Tournament t) {
        return new TournamentResponse(
                t.getId(),
                t.getLichessId(),
                t.getName(),
                t.getSlug(),
                t.getState(),
                t.getFormat(),
                t.getTimeControl(),
                t.getStartsAt(),
                t.getImageUrl(),
                t.getNextRound() != null ? t.getNextRound().getId() : null
        );
    }

    private RoundResponse toRoundResponse(Round r) {
        return new RoundResponse(
                r.getId(),
                r.getLichessId(),
                r.getName(),
                r.getSlug(),
                r.getState(),
                r.isRated(),
                r.getStartsAt()
        );
    }
}
