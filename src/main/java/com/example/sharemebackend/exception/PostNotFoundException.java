package com.example.sharemebackend.exception;

public class PostNotFoundException extends RuntimeException {
    public PostNotFoundException(Long id) {
        super("当前帖子没有找到:" + id);
    }
}
