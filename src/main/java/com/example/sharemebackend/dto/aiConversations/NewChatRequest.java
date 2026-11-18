package com.example.sharemebackend.dto.aiConversations;

import jakarta.validation.constraints.NotBlank;

public record NewChatRequest(
        @NotBlank(message = "Conversation ID is missing")
        String id,

        @NotBlank(message = "对话title不能为空")
        String title
) {
}
