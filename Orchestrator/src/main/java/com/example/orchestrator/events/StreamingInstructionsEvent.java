package com.example.orchestrator.events;

import java.util.List;

public record StreamingInstructionsEvent(List<String> roundIds) {}
