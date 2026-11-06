package com.example.sharemebackend.dto.posts;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SyncPostImagesRequest(
        @NotNull(message = "Images cannot be null.")
        @Size(max = 9, message = "A post can contain at most 9 images.")
        List<@Valid SyncPostImageItemRequest> images
) {
}