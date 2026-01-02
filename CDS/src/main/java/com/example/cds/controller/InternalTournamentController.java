package com.example.cds.controller;

import com.example.cds.DTOs.CreateTournamentReq;
import com.example.cds.entities.Tournament;
import com.example.cds.service.TournamentIngenstionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/tournaments")
@RequiredArgsConstructor
public class InternalTournamentController {
    private final TournamentIngenstionService ingestionService;

    @PostMapping
    public ResponseEntity<String> createTournament(
            @RequestBody List<CreateTournamentReq> reqs
    ) {
        System.out.println("Tournament ingestion request");
        ingestionService.addTournaments(reqs);
        return ResponseEntity.ok("Tournaments ingested");
    }

}
