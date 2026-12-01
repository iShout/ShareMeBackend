package com.example.sharemebackend.dto.search;

public record PostEvidence(
        String postId,
        String title,
        String content,
        String excerpt
) {
}
