package com.example.cds.messages.events;

import com.example.cds.enums.NotificationChannels;
import com.example.cds.enums.NotificationType;

import java.util.List;
import java.util.Set;

public record UserCreatedEvent(
    String username,
    String firstName,
    String lastName,
    String email,
    Set<NotificationType> enabledTypes,
    List<NotificationChannels> channels
){}
