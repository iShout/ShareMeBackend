package com.example.sharemebackend.messaging;

import com.example.sharemebackend.entity.MessageEventType;
import com.example.sharemebackend.entity.MessageOutbox;
import com.example.sharemebackend.hot_posts.HotPostPayload;
import com.example.sharemebackend.mappers.MessageOutboxMapper;
import com.example.sharemebackend.notifications.payloads.NotificationPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;

@Service
public class MessageService {
    private final MessageOutboxMapper messageOutboxMapper;
    private final JsonMapper jsonMapper;
    private static final Logger log =
            LoggerFactory.getLogger(MessageService.class);
    private final ApplicationEventPublisher events;

    public MessageService(
            MessageOutboxMapper messageOutboxMapper,
            JsonMapper jsonMapper,
            ApplicationEventPublisher events
    ) {
        this.messageOutboxMapper = messageOutboxMapper;
        this.jsonMapper = jsonMapper;
        this.events = events;
    }

    public long addPostIndexRefreshMessage(PostPayload payload) {
        return addNewMessage(MessageEventType.POST_INDEX_REFRESH, payload);
    }

    public void addNotificationMessage(NotificationPayload payload) {
        if (payload.actorId() != payload.recipientId()) {
            addNewMessage(MessageEventType.NOTIFICATIONS, payload);
        }
    }

    public long addHotPostMessage(HotPostPayload payload){
        return addNewMessage(MessageEventType.HOT_POSTS, payload);
    }

    private long addNewMessage(MessageEventType eventType, Object payload) {
        LocalDateTime now = LocalDateTime.now();
        String payloadJson = jsonMapper.writeValueAsString(payload);
        MessageOutbox messageRecord = new MessageOutbox(eventType, payloadJson, now);

        if (messageOutboxMapper.insert(messageRecord) != 1) {
            throw new IllegalStateException("写入 Outbox 失败");
        }

        events.publishEvent(new OutboxCreated(messageRecord.getId()));
        return messageRecord.getId();
    }

    public record OutboxCreated(long id) {}
}
