package com.example.sharemebackend.dto.posts;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SyncPostImageItemRequest(
        Long imageId,

        @Min(
                value = 0,
                message = "New file index cannot be negative."
        )
        Integer newFileIndex,

        @NotNull(message = "Sort is required.")
        @Min(value = 1, message = "Sort cannot be less than 1.")
        @Max(value = 9, message = "Sort cannot be greater than 9.")
        Integer sortOrder
) {
}