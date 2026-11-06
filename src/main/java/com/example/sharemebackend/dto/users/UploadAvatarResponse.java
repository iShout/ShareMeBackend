package com.example.sharemebackend.dto.users;

public record UploadAvatarResponse(
        Long userid,
        String imageUrl
) {
}
