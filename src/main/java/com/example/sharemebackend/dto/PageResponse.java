package com.example.sharemebackend.dto;

import java.util.List;

public record PageResponse<T>(
        List<T> items,
        long size,
        long page,
        long total,
        long totalPages
) {
}
