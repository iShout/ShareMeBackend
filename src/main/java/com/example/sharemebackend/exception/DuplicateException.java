package com.example.sharemebackend.exception;

public class DuplicateException extends RuntimeException {
    public DuplicateException(String fieldName) {
        super(fieldName+"已经被注册");
    }
}
