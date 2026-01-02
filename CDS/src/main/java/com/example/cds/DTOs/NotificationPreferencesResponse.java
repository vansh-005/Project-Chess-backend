package com.example.cds.DTOs;

import com.example.cds.enums.NotificationChannels;

import java.util.List;

public record NotificationPreferencesResponse(
        boolean notifyBlunder,
        boolean notifyBrilliant,
        boolean notifyMistake,
        boolean notifyGameStart,
        boolean notifyGameEnd,
        List<NotificationChannels> notificationChannels
) {}
