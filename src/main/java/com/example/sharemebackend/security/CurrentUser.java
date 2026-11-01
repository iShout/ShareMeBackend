package com.example.sharemebackend.security;

public record CurrentUser(
        Long id,
        String username,
        String email,
        String nickname
) {
}
