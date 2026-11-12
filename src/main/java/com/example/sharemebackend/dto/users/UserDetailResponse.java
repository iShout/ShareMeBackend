package com.example.sharemebackend.dto.users;

public record UserDetailResponse(
        String username,
        String nickname,
        String bio,
        long followers,
        long followings,
        Boolean isFollowing
) {
}
