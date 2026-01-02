package com.example.cds.messages.events;

import com.example.cds.enums.SubscriptionAction;
import com.example.cds.enums.TargetType;

import java.time.Instant;

public record SubscriptionChangedEvent(
        String eventId,
        String username,
        TargetType targetType,
        String targetId,
        SubscriptionAction action,
        Instant occuredAt
) {
}
