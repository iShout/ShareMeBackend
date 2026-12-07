package com.example.sharemebackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@TableName("message_outbox")
@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
public class MessageOutbox {
    @TableId(type = IdType.AUTO)
    private Long id;
    private MessageEventType eventType;
    private String payload;
    private MessageStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime publishedAt;
    private LocalDateTime processedAt;

    public MessageOutbox(
            MessageEventType eventType,
            String payload,
            LocalDateTime createdAt
    ) {
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = createdAt;
        this.status = MessageStatus.PENDING;
        this.publishedAt = null;
        this.processedAt = null;
    }
}
