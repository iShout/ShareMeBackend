package com.example.sharemebackend.search;

public record PostSourceRow(
        long postId,
        String title,
        String content,
        long categoryId,
        String categoryName
) {
}
