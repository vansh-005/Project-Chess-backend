package com.example.orchestrator.events;


import com.example.orchestrator.enums.NotificationType;

import java.time.Instant;
import java.util.List;

public record NotificationEvent (
        String eventId, // For idempotency
        NotificationType notificationType,
        List<TargetRef> targets,
        MoveData moveData,
        Instant occurredAt
){}
