package com.example.sharemebackend.dto.notifications;

import com.example.sharemebackend.notifications.NotificationTypes;

import java.time.LocalDateTime;

public record NotificationListItem(
        long notificationId,
        long recipientId,
        long actorId,
        NotificationTypes type,
        Long postId,
        String actorNickname,
        String actorAvatarUrl,
        Long commentId,
        String commentContent,
        LocalDateTime createdAt,
        LocalDateTime readAt
) {}
