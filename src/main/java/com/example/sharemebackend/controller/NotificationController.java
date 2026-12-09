package com.example.sharemebackend.controller;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.notifications.NotificationListItem;
import com.example.sharemebackend.dto.notifications.UnreadNotificationsResponse;
import com.example.sharemebackend.entity.Notification;
import com.example.sharemebackend.mappers.NotificationsMapper;
import com.example.sharemebackend.notifications.NotificationService;
import com.example.sharemebackend.notifications.NotificationTypes;
import com.example.sharemebackend.security.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
    private final ConcurrentHashMap<Long, SseEmitter> connections = new ConcurrentHashMap<>();
    private final CurrentUserProvider currentUserProvider;
    private final NotificationsMapper notificationsMapper;
    private final NotificationService notificationService;

    public NotificationController(
            CurrentUserProvider currentUserProvider,
            NotificationsMapper notificationsMapper,
            NotificationService notificationService
    ){
        this.currentUserProvider = currentUserProvider;
        this.notificationsMapper = notificationsMapper;
        this.notificationService = notificationService;
    }

    @GetMapping("/unread")
    public UnreadNotificationsResponse getUnreadNotifications() {
        return notificationsMapper.countUnread(currentUserProvider.getCurrentUser().id());
    }

    @GetMapping("/comments")
    public PageResponse<NotificationListItem> getCommentNotifications(
            @RequestParam(name = "page", defaultValue = "1") int page
    ) {
        return notificationService.getNotifications(page, NotificationTypes.POST_COMMENT);
    }

    @GetMapping("/likes-and-saves")
    public PageResponse<NotificationListItem> getLikeAndSaveNotifications(
            @RequestParam(name = "page", defaultValue = "1") int page
    ) {
        return notificationService.getNotifications(page, NotificationTypes.POST_LIKE, NotificationTypes.POST_SAVE);
    }

    @GetMapping("/follows")
    public PageResponse<NotificationListItem> getFollowNotifications(
            @RequestParam(name = "page", defaultValue = "1") int page
    ) {
        return notificationService.getNotifications(page, NotificationTypes.USER_FOLLOWED);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() throws IOException {
        long userId = currentUserProvider.getCurrentUser().id();
        var emitter = new SseEmitter(60_000L);

        emitter.onCompletion(() -> connections.remove(userId, emitter));
        emitter.onError(error -> connections.remove(userId, emitter));
        emitter.onTimeout(() -> {
            connections.remove(userId, emitter);
            emitter.complete();
        });

        emitter.send(SseEmitter.event().name("ready").data("ok"));

        var previous = connections.put(userId, emitter);
        if (previous != null) {
            previous.complete();
        }
        return emitter;
    }

    @Async
    @TransactionalEventListener
    public void push(NotificationService.NotificationCreated event) {
        var emitter = connections.get(event.recipientId());
        if (emitter == null) {
            return;
        }

        var notification = notificationsMapper.findResponse(event.notificationId(), event.recipientId());
        if (notification == null) {
            return;
        }

        try {
            emitter.send(SseEmitter.event()
                    .name("notification.created")
                    .data(notification, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException exception) {
            connections.remove(event.recipientId(), emitter);
        }
    }

    @PatchMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable("id") long id) {
        long userId = currentUserProvider.getCurrentUser().id();

        notificationsMapper.update(new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getId, id)
                .eq(Notification::getRecipientId, userId)
                .isNull(Notification::getReadAt)
                .set(Notification::getReadAt, LocalDateTime.now()));
    }

    @PatchMapping("/readAll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll() {
        long userId = currentUserProvider.getCurrentUser().id();

        notificationsMapper.update(new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getRecipientId, userId)
                .isNull(Notification::getReadAt)
                .set(Notification::getReadAt, LocalDateTime.now()));
    }
}
