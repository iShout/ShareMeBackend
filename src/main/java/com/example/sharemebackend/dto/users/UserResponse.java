package com.example.sharemebackend.dto.users;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.example.sharemebackend.entity.UserRole;
import com.example.sharemebackend.entity.UserStatus;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String username,
        String email,
        String nickname,
        String avatarUrl
) {
}
