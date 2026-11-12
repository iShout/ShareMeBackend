package com.example.sharemebackend.controller;

import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.comments.ChildrenCommentsList;
import com.example.sharemebackend.dto.comments.CommentsListResponse;
import com.example.sharemebackend.dto.comments.MakeCommentRequest;
import com.example.sharemebackend.services.PostCommentsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/comments")
public class PostCommentController {
    private final PostCommentsService postCommentsService;

    public PostCommentController(
            PostCommentsService postCommentsService
    ){
        this.postCommentsService = postCommentsService;
    }

    @GetMapping
    public PageResponse<CommentsListResponse<ChildrenCommentsList>> getCommentsList(
            @RequestParam("postId") long postId,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return postCommentsService.getCommentsList(postId, page, size);
    }

    @GetMapping("/replies")
    public PageResponse<ChildrenCommentsList> getChildrenCommentsList(
            @RequestParam("postId") long postId,
            @RequestParam("rootCommentId") long rootCommentId,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size
    ) {
        return postCommentsService.getChildrenCommentsList(postId, rootCommentId, page, size);
    }

    @PostMapping("/create")
    public long makeComment(@Valid @ModelAttribute MakeCommentRequest request) {
        return postCommentsService.makeComments(request);
    }
}
