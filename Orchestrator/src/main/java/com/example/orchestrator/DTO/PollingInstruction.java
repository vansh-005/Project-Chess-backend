package com.example.orchestrator.DTO;

public record PollingInstruction(
        String roundId,
        long pollIntervalMs,
        boolean enabled
) {}
