package com.example.orchestrator.events;

public record ClassificationEvent(String roundId, String gameId, String pgn) {}

// Remove this it is ambigous
