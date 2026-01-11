package com.example.cds.controller;

import com.example.cds.DTOs.RoundResponse;
import com.example.cds.DTOs.TournamentResponse;
import com.example.cds.entities.Round;
import com.example.cds.entities.Tournament;
import com.example.cds.enums.State;
import com.example.cds.service.TournamentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tournaments")
@RequiredArgsConstructor
public class TournamentController {

    private final TournamentService tournamentService;

    @GetMapping
    public Page<TournamentResponse> getAll(
            @RequestParam List<State> state,
            Pageable pageable
    ) {
        return tournamentService.getTournaments(state, pageable);
    }

    @GetMapping("/{tournamentId}")
    public TournamentResponse get(@PathVariable String tournamentId) {
        return tournamentService.getTournament(tournamentId);
    }

    @GetMapping("/{tournamentId}/rounds")
    public List<RoundResponse> getRounds(@PathVariable String tournamentId) {
        return tournamentService.getTournamentRounds(tournamentId);
    }

    // Look at this ones working
    @GetMapping("/nextRound")
    public RoundResponse nextRound() {
        return tournamentService.getNextRound();
    }
}
