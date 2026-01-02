package com.example.cds.DTOs;

import com.example.cds.enums.NotificationChannels;

import java.io.Serializable;
import java.util.List;

/**
 * DTO for {@link com.example.cds.entities.NotificationPreferences}
 */
public record NotificationPreferencesUpdateRes(boolean notifyBlunder, boolean notifyBrilliant, boolean notifyMistake,
                                               boolean notifyGameStart, boolean notifyGameEnd,
                                               List<NotificationChannels> notificationChannel) implements Serializable {
}