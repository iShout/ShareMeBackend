package com.example.sharemebackend.dto.posts;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record QueryPostListRequest(
        @NotNull(message = "分页参数size不能为空")
        @Min(1)
        @Max(100)
        Integer size,

        @NotNull(message = "分页参数page不能为空")
        @Min(1)
        Integer page,

        Long userId,

        PostListSort sort
) {
    public QueryPostListRequest {
        size = size == null ? 20 : size;
        page = page == null ? 1 : page;
        sort = sort == null ? PostListSort.DEFAULT : sort;
    }
}
