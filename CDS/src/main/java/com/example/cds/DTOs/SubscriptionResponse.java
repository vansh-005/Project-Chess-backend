package com.example.cds.DTOs;

import com.example.cds.enums.TargetType;

import java.time.LocalDateTime;

public record SubscriptionResponse(
        Long id,
        TargetType targetType,
        String targetId,
        LocalDateTime createdAt
) {}
