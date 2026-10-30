package com.example.sharemebackend.dto;

import java.util.Map;

public record ApiErrorResponse (
        int statusCode,
        String message,
        Map<String,String> fieldErrors
){
}
