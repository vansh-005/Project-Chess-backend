package com.example.orchestrator.services;

import com.example.orchestrator.events.OngoingRoundsSnapshotEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InProcessRoundEventPublisher implements RoundEventPublisher{

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publishRoundStarted(OngoingRoundsSnapshotEvent event){
        eventPublisher.publishEvent(event);
    }

}
