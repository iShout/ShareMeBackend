package com.example.sharemebackend.dto.posts;

public record PostDetailResponse(
        long postId,
        long categoryId,
        String title,
        String content,
        String createdAt,

        long userId,
        String nickname,
        String username,
        String avatar,

        Boolean isLiked,
        Integer likeCount,
        Boolean isSaved,
        Integer saveCount
) {
}
