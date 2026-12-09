package com.example.sharemebackend.controller;

import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.posts.*;
import com.example.sharemebackend.dto.search.PostEvidence;
import com.example.sharemebackend.dto.search.PostSearchRequest;
import com.example.sharemebackend.dto.search.PostSearchResponse;
import com.example.sharemebackend.entity.PostActions;
import com.example.sharemebackend.mappers.PostsMapper;
import com.example.sharemebackend.messaging.MessageService;
import com.example.sharemebackend.search.PostSourceRow;
import com.example.sharemebackend.search.PostVectorService;
import com.example.sharemebackend.services.PostSearchService;
import com.example.sharemebackend.services.PostsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/posts")
public class PostController {
    private final PostsService postsService;
    private final PostSearchService postSearchService;
    private final MessageService messageService;
    private final PostsMapper postsMapper;

    public PostController(
            PostsService postsService,
            PostSearchService postSearchService,
            MessageService messageService,
            PostsMapper postsMapper
    ){
        this.postsService = postsService;
        this.postSearchService = postSearchService;
        this.messageService = messageService;
        this.postsMapper = postsMapper;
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

    @PostMapping("/me/{source}")
    public PageResponse<PostListItem> getMyPostsBySource(
            @PathVariable PostListSource source,
            @Valid @RequestBody QueryPostListRequest request
    ) {
        return postsService.getMyPostsBySource(request, source);
    }

    @PostMapping("/{postId}/view")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recordPostView(@PathVariable Long postId) {
        postsService.recordPostView(postId);
    }

    @GetMapping("/{postId}/detail")
    public PostDetailResponse getPostDetail(
            @PathVariable Long postId
    ){
        return postsService.getPostDetail(postId);
    }

    @GetMapping("/{postId}/like")
    public PostSaveAndLikeResponse postLike(
            @PathVariable Long postId
    ){
        return postsService.saveOrLike(postId, PostActions.LIKE);
    }


    @GetMapping("/{postId}/save")
    public PostSaveAndLikeResponse postSave(
            @PathVariable Long postId
    ){
        return postsService.saveOrLike(postId, PostActions.SAVE);
    }

    @GetMapping("/{postId}/like/cancel")
    public void postLikeCancel(
            @PathVariable Long postId
    ){
        postsService.cancelSaveOrLike(postId,PostActions.LIKE);
    }
    @GetMapping("/{postId}/save/cancel")
    public void postSaveCancel(
            @PathVariable Long postId
    ){
        postsService.cancelSaveOrLike(postId,PostActions.SAVE);
    }

    @PostMapping("/search/semantic")
    public PostSearchResponse searchSemantic(
            @Valid
            @RequestBody
            PostSearchRequest request
    ){
        return new PostSearchResponse(postSearchService.search(request.query().trim()));
    }

    @DeleteMapping("/{postId}/delete")
    public long deletePost(
            @PathVariable
            Long postId
    ){
        return postsService.deletePost(postId);
    }

    @PutMapping("/{postId}/update")
    public CreatePostResponse updatePost(
            @PathVariable
            Long postId,

            @Valid
            @RequestBody
            CreatePostRequest request
    ){
        return postsService.updatePost(postId,request);
    }
}
