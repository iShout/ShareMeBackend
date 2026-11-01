package com.example.sharemebackend.dto.posts;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(
        @NotBlank(message = "Category is missing")
        Long categoryId,

        @NotBlank(message = "Post title cannot be empty.")
        @Size(max = 50,message = "Post title max 50 words.")
        String title,

        @NotBlank(message = "Post content cannot be empty.")
        String text
) {
}
