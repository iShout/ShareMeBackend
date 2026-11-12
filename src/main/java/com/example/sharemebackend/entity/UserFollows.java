package com.example.sharemebackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@TableName("user_follows")
public class UserFollows {
    private Long followerId;
    private Long followingId;
    private LocalDateTime createdAt;
}
