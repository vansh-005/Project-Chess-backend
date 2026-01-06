package com.example.cds.DTOs;

public record TokenResponse(
        String accessToken,
        String refreshToken
){}
