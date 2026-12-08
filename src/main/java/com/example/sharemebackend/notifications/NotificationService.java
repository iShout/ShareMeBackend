package com.example.sharemebackend.notifications;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.notifications.NotificationListItem;
import com.example.sharemebackend.entity.Notification;
import com.example.sharemebackend.mappers.NotificationsMapper;
import com.example.sharemebackend.messaging.MessageService;
import com.example.sharemebackend.notifications.payloads.CommentNotificationPayload;
import com.example.sharemebackend.notifications.payloads.LikeNotificationPayload;
import com.example.sharemebackend.notifications.payloads.NotificationPayload;
import com.example.sharemebackend.notifications.payloads.SaveNotificationPayload;
import com.example.sharemebackend.security.CurrentUserProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NotificationService {
    private static final int PAGE_SIZE = 30;

    private final NotificationsMapper notificationsMapper;
    private final CurrentUserProvider currentUserProvider;
    private final ApplicationEventPublisher events;

    public NotificationService(
            NotificationsMapper notificationsMapper,
            CurrentUserProvider currentUserProvider,
            ApplicationEventPublisher events
    ){
        this.notificationsMapper = notificationsMapper;
        this.currentUserProvider = currentUserProvider;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationListItem> getNotifications(int pageNumber, NotificationTypes... types) {
        if (pageNumber < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "页码必须大于等于 1");
        }

        long userId = currentUserProvider.getCurrentUser().id();
        var page = new Page<NotificationListItem>(pageNumber, PAGE_SIZE);
        var notifications = notificationsMapper.findPage(page, userId, List.of(types));
        return new PageResponse<>(
                notifications,
                page.getSize(),
                page.getCurrent(),
                page.getTotal(),
                page.getPages()
        );
    }

    @Transactional
    public long addNotification(long eventId, NotificationPayload payload) {
        Long postId = switch (payload.type()) {
            case USER_FOLLOWED -> null;
            case POST_LIKE -> ((LikeNotificationPayload) payload).postId();
            case POST_SAVE -> ((SaveNotificationPayload) payload).postId();
            case POST_COMMENT -> ((CommentNotificationPayload) payload).postId();
        };

        if (postId != null && postId <= 0) {
            throw new IllegalArgumentException("通知缺少有效的 postId，eventId=" + eventId);
        }

        return addNewNotification(eventId, payload, postId);
    }

    private long addNewNotification(long eventId, NotificationPayload payload, Long postId) {
        var notification = new Notification(
                eventId, payload.recipientId(), payload.actorId(), payload.type()
        );
        notification.setPostId(postId);
        if (payload instanceof CommentNotificationPayload comment) {
            notification.setCommentId(comment.commentId());
        }

        try {
            if (notificationsMapper.insert(notification) != 1) {
                throw new IllegalStateException("写入通知失败，eventId=" + eventId);
            }
        } catch (DuplicateKeyException exception) {
            var existing = notificationsMapper.selectOne(new LambdaQueryWrapper<Notification>()
                    .eq(Notification::getEventId, eventId));
            if (existing == null) {
                throw exception;
            }
            return existing.getId();
        }

        // notification同步之后，尝试SSE推送给web
        events.publishEvent(new NotificationCreated(
                notification.getId(),
                notification.getRecipientId()
        ));

        return notification.getId();
    }

    public record NotificationCreated(long notificationId, long recipientId) {}
}
