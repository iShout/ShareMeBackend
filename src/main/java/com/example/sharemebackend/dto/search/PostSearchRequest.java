package com.example.sharemebackend.dto.search;

import jakarta.validation.constraints.NotBlank;

public record PostSearchRequest(
        @NotBlank
        String query
) {
}
