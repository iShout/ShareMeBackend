package com.example.sharemebackend.hot_posts;

public record HotPostPayload(
        long postId,
        HotPostActionType action

) {
}
