package com.example.sharemebackend.dto.comments;

import java.util.List;

public record CommentsListResponse<T>(
        Long userId,
        String nickname,
        String avatar,
        Long postId,
        Long commentId,
        String commentContent,
        String createdAt,
        Integer replyCount,
        List<T> childrenComments
) {
}
