package com.example.orchestrator.events;


import com.example.orchestrator.enums.TargetType;

public record TargetRef(
        TargetType targetType,
        String targetId
){}
