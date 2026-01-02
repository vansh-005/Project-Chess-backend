package com.example.orchestrator.messages;

import com.example.orchestrator.events.RoundStartEvent;

public interface RoundDomainPublisher {
    void publishRoundStarted(RoundStartEvent event);
}
