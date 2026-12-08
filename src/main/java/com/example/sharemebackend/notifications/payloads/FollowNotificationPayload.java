package com.example.sharemebackend.notifications.payloads;

import com.example.sharemebackend.notifications.NotificationTypes;

public record FollowNotificationPayload(
        long recipientId,
        long actorId
) implements NotificationPayload {
    @Override
    public NotificationTypes type() {
        return NotificationTypes.USER_FOLLOWED;
    }
}
