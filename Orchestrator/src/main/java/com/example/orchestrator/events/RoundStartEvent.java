package com.example.orchestrator.events;

import java.time.Instant;

public record RoundStartEvent(
        String roundId,
        Instant occurredAt
){}
