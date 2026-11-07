package com.example.sharemebackend.dto.posts;

public record PostListItem(
        long postId,
        String title,
        String image,
        long userId,
        String nickname,
        String username,
        String avatar,
        Integer likeCount,
        Boolean isLiked
) {
}
