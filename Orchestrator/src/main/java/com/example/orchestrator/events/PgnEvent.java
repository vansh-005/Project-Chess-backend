package com.example.orchestrator.events;

public record PgnEvent(
        String roundId,
        String gameId,
        String rawPgn
)
{}

