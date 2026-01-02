package com.example.cds.service;

import com.example.cds.DTOs.GameStatusResponse;
import com.example.cds.entities.Game;
import com.example.cds.entities.GameReport;
import com.example.cds.repositories.GameRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class GameService {

    private final GameRepository gameRepository;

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
}
