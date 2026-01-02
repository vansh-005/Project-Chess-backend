package com.example.cds.DTOs;

import com.example.cds.enums.State;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.URL;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

/**
 * DTO for {@link com.example.cds.entities.Tournament}
 */
public record CreateTournamentReq(
        TourDto tour,
        List<RoundDto> rounds,
        String defaultRoundId
) {}
