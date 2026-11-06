package com.example.sharemebackend.dto.posts;

public record PostImageResponse(
        Long imageId,
        Long postId,
        String imageUrl,
        int width,
        int height,
        int sortOrder
) {
}
