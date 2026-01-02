package com.example.cds.DTOs;


import com.example.cds.enums.State;

import java.time.Instant;

public record RoundResponse(
        Long id,
        String lichessId,
        String name,
        String slug,
        State state,
        boolean rated,
        Instant startsAt
) {}
