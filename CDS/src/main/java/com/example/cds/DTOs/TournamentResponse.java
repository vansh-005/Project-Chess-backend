package com.example.cds.DTOs;

import com.example.cds.enums.State;

import java.time.Instant;

public record TournamentResponse(
        Long id,
        String lichessId,
        String name,
        String slug,
        State state,
        String format,
        String timeControl,
        Instant startsAt,
        String imageUrl,
        Long nextRoundId
) {}
