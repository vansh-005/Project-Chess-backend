package com.example.orchestrator.DTO;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LichessPlayer(
        String name,
        String title,
        Integer rating,
        Long fideId,
        String fed,
        Integer played,
        Double score,
        Integer ratingDiff,
        Integer performance,
        Integer rank
) {}
