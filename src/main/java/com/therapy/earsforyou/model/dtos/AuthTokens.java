package com.therapy.earsforyou.model.dtos;

public record AuthTokens (
        String accessToken,
        String refreshToken
){}
