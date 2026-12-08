package com.example.sharemebackend.dto.notifications;

import com.example.sharemebackend.notifications.NotificationTypes;

public record NotificationResponse(
        long notificationId,
        long recipientId,
        long actorId,
        NotificationTypes type,
        Long postId,
        String actorNickname,
        String actorAvatarUrl,
        Long commentId,
        String commentContent
) {}
