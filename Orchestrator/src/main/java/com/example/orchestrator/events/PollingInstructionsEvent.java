package com.example.orchestrator.events;

//import com.example.orchestrator.DTO.PollingInstruction;

import com.example.orchestrator.DTO.PollingInstruction;

import java.util.List;

public record PollingInstructionsEvent(List<PollingInstruction> instructions) {}
