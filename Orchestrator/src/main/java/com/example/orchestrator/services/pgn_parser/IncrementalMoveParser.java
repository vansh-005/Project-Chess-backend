package com.example.orchestrator.services.pgn_parser;

public interface IncrementalMoveParser {

    Position applyMove(GameState state, String sanMove);
}
