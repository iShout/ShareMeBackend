package com.example.sharemebackend.controller;

import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.posts.CreatePostRequest;
import com.example.sharemebackend.dto.posts.CreatePostResponse;
import com.example.sharemebackend.dto.posts.PostListItem;
import com.example.sharemebackend.dto.posts.QueryPostListRequest;
import com.example.sharemebackend.services.PostsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/posts")
public class PostController {
    private final PostsService postsService;

    public PostController(
            PostsService postsService
    ){
        this.postsService = postsService;
    }

    @PostMapping("/new")
    public CreatePostResponse createPost(
            @Valid
            @RequestBody
            CreatePostRequest request
    ){
        return this.postsService.createPost(request);
    }

    @PostMapping("/list")
    public PageResponse<PostListItem> getPostsList(
            @Valid
            @RequestBody
            QueryPostListRequest request
    ){
        return postsService.getPostsByPagination(request);
    }

}
