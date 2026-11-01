package com.example.sharemebackend.services;

import com.example.sharemebackend.mappers.PostsMapper;

public class PostsService {
    private final PostsMapper postsMapper;

    public PostsService(
            PostsMapper postsMapper
    ){
        this.postsMapper = postsMapper;
    }

//    public CreatePostResponse createPost(CreatePostRequest request){
//
//    }
}
