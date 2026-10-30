package com.example.sharemebackend.dto.users;

import jakarta.validation.constraints.NotBlank;

public record UserCreateRequest(
        @NotBlank(message = "用户名不能为空")
        String username,

        @NotBlank(message = "Password cannot be empty.")
        String password,

        String email,
        String nickname

) {
}
