package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.comments.ChildrenCommentsList;
import com.example.sharemebackend.dto.comments.CommentsListResponse;
import com.example.sharemebackend.dto.comments.MakeCommentRequest;
import com.example.sharemebackend.entity.Post;
import com.example.sharemebackend.entity.PostComments;
import com.example.sharemebackend.entity.PostStatus;
import com.example.sharemebackend.entity.User;
import com.example.sharemebackend.mappers.PostCommentsMapper;
import com.example.sharemebackend.mappers.PostCommentsMapper.ReplyRow;
import com.example.sharemebackend.mappers.PostCommentsMapper.TopCommentRow;
import com.example.sharemebackend.mappers.PostsMapper;
import com.example.sharemebackend.mappers.UsersMapper;
import com.example.sharemebackend.messaging.MessageService;
import com.example.sharemebackend.notifications.payloads.CommentNotificationPayload;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
public class PostCommentsService {
    private final PostCommentsMapper postCommentsMapper;
    private final CurrentUserProvider currentUserProvider;
    private final UsersMapper usersMapper;
    private final PostsMapper postsMapper;
    private final MessageService messageService;

    public PostCommentsService(
            PostCommentsMapper postCommentsMapper,
            CurrentUserProvider currentUserProvider,
            UsersMapper usersMapper,
            PostsMapper postsMapper,
            MessageService messageService
    ){
        this.postCommentsMapper = postCommentsMapper;
        this.currentUserProvider = currentUserProvider;
        this.usersMapper = usersMapper;
        this.postsMapper = postsMapper;
        this.messageService = messageService;
    }

    // 发送评论
    @Transactional
    public long makeComments(MakeCommentRequest request){
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        LocalDateTime now = LocalDateTime.now();
        if(!checkUserActive(currentUser.id())){
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前用户不可用");
        }

        if(!checkPostActive(request.postId())){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "当前帖子不可用");
        }

        PostComments pc = new PostComments(
                null,
                request.postId(),
                currentUser.id(),
                request.commentContent(),
                request.replyToCommentId(),
                getRootCommentId(request.replyToCommentId(), request.postId()),
                now,
                Boolean.FALSE
        );
        int row = postCommentsMapper.insert(pc);
        if(row != 1){
            throw new IllegalStateException("评论失败");
        }
        Long authorId = postsMapper.getUserIdByPostId(request.postId());
        messageService.addNotificationMessage(new CommentNotificationPayload(
                authorId, currentUser.id(), request.postId(), request.commentContent(), pc.getId()
        ));
        return pc.getId();
    }

    // 分页获取顶层评论及每条评论的首条回复
    @Transactional(readOnly = true)
    public PageResponse<CommentsListResponse<ChildrenCommentsList>> getCommentsList(
            long postId, int page, int size
    ) {
        validateCommentsPage(postId, page, size);

        Page<TopCommentRow> commentPage = new Page<>(page, size);
        List<TopCommentRow> comments = postCommentsMapper.selectTopComments(commentPage, postId);
        if (comments.isEmpty()) {
            return toPageResponse(commentPage, List.of());
        }

        List<Long> rootCommentIds = comments.stream().map(TopCommentRow::commentId).toList();
        Map<Long, ReplyRow> previews = postCommentsMapper.selectReplyPreviews(postId, rootCommentIds)
                .stream()
                .collect(Collectors.toMap(ReplyRow::rootCommentId, Function.identity()));

        List<CommentsListResponse<ChildrenCommentsList>> items = comments.stream()
                .map(comment -> {
                    ReplyRow preview = previews.get(comment.commentId());
                    return new CommentsListResponse<>(
                            comment.userId(),
                            comment.nickname(),
                            comment.avatar(),
                            comment.postId(),
                            comment.commentId(),
                            comment.commentContent(),
                            comment.createdAt(),
                            preview == null ? 0 : preview.replyCount(),
                            preview == null ? List.of() : List.of(toChildrenComment(preview))
                    );
                })
                .toList();

        return toPageResponse(commentPage, items);
    }

    // 展开指定顶层评论下的回复
    @Transactional(readOnly = true)
    public PageResponse<ChildrenCommentsList> getChildrenCommentsList(
            long postId, long rootCommentId, int page, int size
    ) {
        validateCommentsPage(postId, page, size);

        boolean rootExists = postCommentsMapper.exists(new LambdaQueryWrapper<PostComments>()
                .eq(PostComments::getId, rootCommentId)
                .eq(PostComments::getPostId, postId)
                .isNull(PostComments::getRootCommentId)
                .eq(PostComments::getIsDeleted, false));
        if (!rootExists) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "顶层评论不可用");
        }

        Page<ReplyRow> replyPage = new Page<>(page, size);
        List<ChildrenCommentsList> items = postCommentsMapper.selectReplies(replyPage, postId, rootCommentId)
                .stream()
                .map(this::toChildrenComment)
                .toList();

        return toPageResponse(replyPage, items);
    }

    private void validateCommentsPage(long postId, int page, int size) {
        if (page < 1 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分页参数无效");
        }
        if (!checkPostActive(postId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "当前帖子不可用");
        }
    }

    private ChildrenCommentsList toChildrenComment(ReplyRow reply) {
        return new ChildrenCommentsList(
                reply.userId(),
                reply.username(),
                reply.avatar(),
                reply.postId(),
                reply.commentId(),
                reply.commentContent(),
                reply.replyToCommentId(),
                reply.rootCommentId(),
                reply.replyToNickname(),
                reply.createdAt()
        );
    }

    private <T> PageResponse<T> toPageResponse(Page<?> page, List<T> items) {
        return new PageResponse<>(items, page.getSize(), page.getCurrent(), page.getTotal(), page.getPages());
    }

    // 目标账户是否可用
    private Boolean checkUserActive(Long userId){
        return usersMapper.exists(new LambdaQueryWrapper<User>()
                .eq(User::getId,userId)
                .eq(User::getStatus,"ACTIVE")
        );
    }
    // 目标post是否可用
    private Boolean checkPostActive(Long postId){
        return postsMapper.exists(new LambdaQueryWrapper<Post>()
                .eq(Post::getId,postId)
                .eq(Post::getStatus, PostStatus.PUBLISHED)
        );
    }
    private Long getRootCommentId(Long replyToId,Long postId){
        if(replyToId == null){
            return null;
        }
        PostComments pc = postCommentsMapper.selectById(replyToId);
        if(pc == null || pc.getIsDeleted() || pc.getPostId() != postId) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "被回复的评论不可用");
        }

        if(pc.getRootCommentId() == null){
            return pc.getId();
        }else {
            return pc.getRootCommentId();
        }
    }
}
