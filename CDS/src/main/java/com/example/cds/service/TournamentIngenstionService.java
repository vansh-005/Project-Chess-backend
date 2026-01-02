package com.example.cds.service;


import com.example.cds.DTOs.CreateTournamentReq;
import com.example.cds.DTOs.RoundDto;
import com.example.cds.entities.Round;
import com.example.cds.entities.Tournament;
import com.example.cds.enums.State;
import com.example.cds.repositories.RoundRepository;
import com.example.cds.repositories.TournamentRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class TournamentIngenstionService {

    private final TournamentRepository tournamentRepository;
    private final RoundRepository roundRepository;

    public void addTournaments(List<CreateTournamentReq> reqs) {
        for (CreateTournamentReq req : reqs) {
            ingestSingleTournament(req);
        }
    }

    private void ingestSingleTournament(CreateTournamentReq req) {

        // 1️⃣ Upsert Tournament
        Tournament tournament = tournamentRepository
                .findByLichessId(req.tour().id())
                .orElseGet(Tournament::new);

        tournament.setLichessId(req.tour().id());
        tournament.setName(req.tour().name());
        tournament.setSlug(req.tour().slug());
        tournament.setFormat(req.tour().info().format());
        tournament.setTimeControl(req.tour().info().tc());
        tournament.setImageUrl(req.tour().image());
        tournament.setStartsAt(
                Instant.ofEpochMilli(req.tour().dates().get(0))
        );

        State tournamentState = resolveTournamentState(req.rounds());
        tournament.setState(tournamentState);

        tournament = tournamentRepository.save(tournament);

        // 2️⃣ Upsert Rounds
        Map<String, Round> roundMap = new HashMap<>();

        for (RoundDto r : req.rounds()) {

//            Round round = roundRepository
//                    .findByLichessId(r.id())
//                    .orElseGet(Round::new);


            Round round = roundRepository
                    .findByLichessId(r.id())
                    .orElseGet(() -> {
                        Round nr = new Round();
                        nr.setLichessId(r.id());
                        return nr;
                    });

            round.setLichessId(r.id());
            round.setName(r.name());
            round.setSlug(r.slug());
            round.setRated(Boolean.TRUE.equals(r.rated()));
//            round.setStartsAt(Instant.ofEpochMilli(r.startsAt()));
            if (r.startsAt() != null) {
                round.setStartsAt(Instant.ofEpochMilli(r.startsAt()));
                round.setStartsAfterPrevious(false);
            } else {
                round.setStartsAt(null);
                round.setStartsAfterPrevious(true);
            }

            round.setState(resolveRoundState(r));
            round.setTournament(tournament);

            round = roundRepository.save(round);
            roundMap.put(r.id(), round);
        }

        // 3️⃣ Set default / next round
//        if (req.defaultRoundId() != null) {
//            Round next = roundMap.get(req.defaultRoundId());
//            tournament.setNextRound(next);
//        }
        if (req.defaultRoundId() != null && roundMap.containsKey(req.defaultRoundId())) {
            tournament.setNextRound(roundMap.get(req.defaultRoundId()));
        }

    }
    private State resolveTournamentState(List<RoundDto> rounds) {

        boolean anyLive = rounds.stream().anyMatch(r ->
                Boolean.FALSE.equals(r.finished())
                        && r.startsAt() != null
                        && r.startsAt() <= System.currentTimeMillis()
        );

        boolean allFinished = rounds.stream()
                .allMatch(r -> Boolean.TRUE.equals(r.finished()));

        if (anyLive) return State.LIVE;
        if (allFinished) return State.COMPLETED;
        return State.UPCOMING;
    }

    private State resolveRoundState(RoundDto r) {
        if (Boolean.TRUE.equals(r.finished())) return State.COMPLETED;
//        if (r.startsAt() <= System.currentTimeMillis()) return State.LIVE;
        if (r.startsAt() != null) {
            return r.startsAt() <= System.currentTimeMillis()
                    ? State.LIVE
                    : State.UPCOMING;
        }


        return State.UPCOMING;
    }

}
