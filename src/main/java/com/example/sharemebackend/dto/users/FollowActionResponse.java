package com.example.sharemebackend.dto.users;

public record FollowActionResponse(
        Long followingId,
        Long followerId,
        FollowActions action
) {
}
