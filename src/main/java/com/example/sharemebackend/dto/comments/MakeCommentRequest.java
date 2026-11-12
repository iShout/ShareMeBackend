package com.example.sharemebackend.dto.comments;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MakeCommentRequest(
        @NotNull(message = "post id is missing")
        Long postId,
        @NotBlank(message = "comment content is missing")
        String commentContent,

        Long replyToCommentId
) {
}
