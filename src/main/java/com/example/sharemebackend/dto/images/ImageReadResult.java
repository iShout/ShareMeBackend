package com.example.sharemebackend.dto.images;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;

public record ImageReadResult(
        Resource resource,
        String etag,
        CacheControl cacheControl
) {
}
