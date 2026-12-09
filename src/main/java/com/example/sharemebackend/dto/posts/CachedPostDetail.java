package com.example.sharemebackend.dto.posts;

public record CachedPostDetail(
        long postId,
        long categoryId,
        String title,
        String content,
        String createdAt,
        long userId
) {}