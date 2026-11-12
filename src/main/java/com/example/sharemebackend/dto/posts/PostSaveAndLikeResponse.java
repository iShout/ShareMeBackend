package com.example.sharemebackend.dto.posts;

public record PostSaveAndLikeResponse(
        Long postId,
        Long userId,
        String createdAt
) {
}
