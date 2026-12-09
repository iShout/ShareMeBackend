package com.example.sharemebackend.dto.notifications;

public record UnreadNotificationsResponse(long total, long comments, long likesAndSaves, long follows) {}
