package com.example.cds.controller;

import com.example.cds.DTOs.GameStatusResponse;
import com.example.cds.entities.Game;
import com.example.cds.entities.GameReport;
import com.example.cds.service.GameService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
public class GameController {

    private final GameService gameService;

    @GetMapping("/{gameId}")
    public Game get(@PathVariable Long gameId) {
        return gameService.getGame(gameId);
    }

    @GetMapping("/{gameId}/report")
    public GameReport report(@PathVariable Long gameId) {
        return gameService.getGameReport(gameId);
    }

    @GetMapping("/{gameId}/status")
    public GameStatusResponse status(@PathVariable Long gameId) {
        return gameService.getGameStatus(gameId);
    }
}
