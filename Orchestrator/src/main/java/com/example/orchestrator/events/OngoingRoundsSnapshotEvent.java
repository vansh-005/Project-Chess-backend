package com.example.orchestrator.events;

import com.example.orchestrator.DTO.RoundAndTourMetadata;

import java.util.List;

public record OngoingRoundsSnapshotEvent(List<RoundAndTourMetadata> rounds) {}
