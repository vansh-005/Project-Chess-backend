package com.example.orchestrator.services;

import com.example.orchestrator.events.OngoingRoundsSnapshotEvent;

public interface RoundEventPublisher {
    void publishRoundStarted(OngoingRoundsSnapshotEvent event);
}
