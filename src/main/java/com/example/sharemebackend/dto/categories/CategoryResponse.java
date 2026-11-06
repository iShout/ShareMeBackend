package com.example.sharemebackend.dto.categories;

public record CategoryResponse(
        Long id,
        String name,
        String slug
) {
}
