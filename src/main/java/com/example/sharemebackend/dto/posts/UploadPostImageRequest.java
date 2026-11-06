package com.example.sharemebackend.dto.posts;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

public record UploadPostImageRequest(
        @NotNull(message = "Image is missing.")
        MultipartFile file,

        @NotNull(message = "Sort is required.")
        @Min(value = 1)
        @Max(value = 9)
        Integer sortOrder
) {
}
