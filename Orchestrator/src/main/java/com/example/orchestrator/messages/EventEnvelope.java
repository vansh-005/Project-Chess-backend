package com.example.orchestrator.messages;


import java.time.Instant;

public record EventEnvelope(
        String eventId,
        String eventType,
        String source,
        int version,
        Instant occuredAt,
        String payload
) {
}