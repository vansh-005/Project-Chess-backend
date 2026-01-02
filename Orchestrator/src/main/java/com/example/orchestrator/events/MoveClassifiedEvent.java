package com.example.orchestrator.events;

import com.example.orchestrator.services.classificationModule.classification.Classification;

public record MoveClassifiedEvent(
        String gameId,
        Integer moveNumber,
        Classification classification,
        Double evalBefore,
        Double evalAfter
){}
