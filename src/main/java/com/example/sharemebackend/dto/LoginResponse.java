package com.example.sharemebackend.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiredIn
) {
}
