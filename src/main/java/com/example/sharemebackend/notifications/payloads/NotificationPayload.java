package com.example.sharemebackend.notifications.payloads;

import com.example.sharemebackend.notifications.NotificationTypes;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = FollowNotificationPayload.class, name = "USER_FOLLOW"),
        @JsonSubTypes.Type(value = LikeNotificationPayload.class, name = "POST_LIKE"),
        @JsonSubTypes.Type(value = SaveNotificationPayload.class, name = "POST_SAVE"),
        @JsonSubTypes.Type(value = CommentNotificationPayload.class, name = "POST_COMMENT")
})
public interface NotificationPayload {
    long recipientId();

    long actorId();

    NotificationTypes type();
}
