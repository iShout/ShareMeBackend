package com.example.sharemebackend.dto.aiConversations;


public record NewChatResponse(
        String id,
        Long userid,
        String title,
        String createdAt
) {
}
