package com.example.sharemebackend.dto.users;

public record MeDetailResponse(
        String username,
        String email,
        String nickname,
        String bio,
        long saves,
        long likes,
        long followers,
        long followings
) {
}
