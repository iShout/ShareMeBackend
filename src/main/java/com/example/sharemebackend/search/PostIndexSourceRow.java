package com.example.sharemebackend.search;

import com.example.sharemebackend.entity.PostStatus;

public record PostIndexSourceRow(
        long postId,
        String title,
        String content,
        long categoryId,
        String categoryName,
        PostStatus status
) {
    public PostSourceRow toSourceRow() {
        return new PostSourceRow(
                postId,
                title,
                content,
                categoryId,
                categoryName
        );
    }
}
