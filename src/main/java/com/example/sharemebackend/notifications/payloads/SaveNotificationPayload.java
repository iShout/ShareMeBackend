package com.example.sharemebackend.notifications.payloads;

import com.example.sharemebackend.notifications.NotificationTypes;

public record SaveNotificationPayload(
        long recipientId,
        long actorId,
        long postId
) implements NotificationPayload{
    @Override
    public NotificationTypes type() {
        return NotificationTypes.POST_SAVE;
    }
}
