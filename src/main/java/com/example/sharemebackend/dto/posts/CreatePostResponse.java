package com.example.sharemebackend.dto.posts;

public record CreatePostResponse(
        Long id,
        Long categoryId,
        String title
) {
}
