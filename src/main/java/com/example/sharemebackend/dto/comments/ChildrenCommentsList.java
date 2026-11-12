package com.example.sharemebackend.dto.comments;

public record ChildrenCommentsList(
        Long userId,
        String username,
        String avatar,
        Long postId,
        Long commentId,
        String commentContent,
        Long replyToCommentId,
        Long rootCommentId,
        String replyToNickname,
        String createdAt
) {
}
