package com.example.cds.DTOs;

import com.example.cds.enums.TargetType;

public record CreateSubscriptionReq(
        TargetType targetType,
        String targetId
) {}
