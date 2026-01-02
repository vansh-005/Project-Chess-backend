package com.example.cds.messages.events;

import java.time.Instant;

public record RoundStartedEvent (
        String roundId,
        Instant occurredAt
){}

