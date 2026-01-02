package com.example.cds.DTOs;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * DTO for {@link com.example.cds.entities.User}
 */

public record UserResponse(String username, String firstName, String lastName, String email,
                           LocalDateTime createdAt,         NotificationPreferencesResponse notificationPreferences
) implements Serializable {
}

