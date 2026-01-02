package com.example.cds.DTOs;

import com.example.cds.entities.NotificationPreferences;
import com.example.cds.enums.NotificationChannels;

import java.io.Serializable;
import java.util.List;

/**
 * DTO for {@link NotificationPreferences}
 */
public record UpdateNotifPrefReq(
        boolean notifyBlunder,
        boolean notifyBrilliant,
        boolean notifyMistake,
        boolean notifyGameStart,
        boolean notifyGameEnd,
        boolean notifyInaccuracy,
        boolean notifyBest,
        boolean notifyExcellent,
        boolean notifyGood,
        List<NotificationChannels> notificationChannel){
}