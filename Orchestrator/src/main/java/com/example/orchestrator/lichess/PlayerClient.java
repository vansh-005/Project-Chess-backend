package com.example.orchestrator.lichess;

import com.example.orchestrator.DTO.LichessPlayer;

import java.util.List;

public interface PlayerClient {
    List<LichessPlayer> getTournamentPlayers(String tournamentId);
}
