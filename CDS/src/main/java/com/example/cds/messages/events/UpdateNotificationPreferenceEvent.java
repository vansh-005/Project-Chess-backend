package com.example.cds.messages.events;

import com.example.cds.enums.NotificationChannels;
import com.example.cds.enums.NotificationType;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public record UpdateNotificationPreferenceEvent(
        String username,
        Set<NotificationType> notificationTypes,
        List<NotificationChannels> notificationChannels,
        Instant updatedAt
){}
