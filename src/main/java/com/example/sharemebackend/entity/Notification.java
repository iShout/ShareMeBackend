package com.example.sharemebackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.sharemebackend.notifications.NotificationTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@TableName("notifications")
@Getter
@Setter
@NoArgsConstructor
public class Notification {
    @TableId(type = IdType.AUTO)
    private long id;
    private long eventId;
    private long recipientId;
    private long actorId;
    private NotificationTypes notificationType;
    private Long postId;
    private Long commentId;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;

    public Notification(long eventId,long recipientId, long actorId,NotificationTypes notificationType){
        this.eventId = eventId;
        this.recipientId = recipientId;
        this.actorId = actorId;
        this.notificationType = notificationType;
        this.createdAt = LocalDateTime.now();
        this.readAt = null;
    }

}
