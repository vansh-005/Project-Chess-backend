package com.example.orchestrator.events;

import java.time.Instant;

public record PollerRateLimitEvent(String roundId, Instant retryAfter) {}
