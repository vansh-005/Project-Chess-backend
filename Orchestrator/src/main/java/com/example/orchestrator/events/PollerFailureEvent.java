package com.example.orchestrator.events;

public record PollerFailureEvent(String roundId, String message) {}

