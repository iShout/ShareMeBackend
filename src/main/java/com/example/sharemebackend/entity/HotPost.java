package com.example.sharemebackend.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@TableName("hot_posts")
@Getter
@Setter
@AllArgsConstructor
public class HotPost {
    @TableId
    private long postId;
    private LocalDateTime hotSince;
    private LocalDateTime expiresAt;
}
