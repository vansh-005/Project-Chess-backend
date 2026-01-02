package com.example.cds.messages.events;

import java.time.Instant;

public record UserUpdateEvent (
    String eventId,
    String username,
    String email,
    String firstName,
    String lastName,
    Instant occuredAt
){}
