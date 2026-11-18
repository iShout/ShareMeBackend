package com.example.sharemebackend.dto.aiConversations;

import jakarta.validation.constraints.NotBlank;

public record UpdateChatTitleRequest(
        @NotBlank(message = "Conversation ID is missing")
        String id,

        @NotBlank(message = "更新的title不能为空")
        String title
) {
}
