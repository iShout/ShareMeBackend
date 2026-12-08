package com.example.sharemebackend.notifications.payloads;

import com.example.sharemebackend.notifications.NotificationTypes;

public record CommentNotificationPayload (
        long recipientId,
        long actorId,
        long postId,
        String comment,
        Long commentId
) implements NotificationPayload {
    @Override
    public NotificationTypes type() {
        return NotificationTypes.POST_COMMENT;
    }
}
