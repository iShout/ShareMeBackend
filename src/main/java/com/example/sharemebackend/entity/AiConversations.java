package com.example.sharemebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@AllArgsConstructor
@Getter
@Setter
@TableName("ai_conversations")
public class AiConversations {
    String id;
    Long userId;
    String title;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
