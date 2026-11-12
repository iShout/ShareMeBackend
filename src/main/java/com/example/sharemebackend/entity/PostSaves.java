package com.example.sharemebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@TableName("post_saves")
public class PostSaves {
    private Long userId;
    private Long postId;
    private LocalDateTime createdAt;
}
