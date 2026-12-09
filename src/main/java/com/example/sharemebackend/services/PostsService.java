package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.posts.*;
import com.example.sharemebackend.entity.*;
import com.example.sharemebackend.exception.PostNotFoundException;
import com.example.sharemebackend.hot_posts.HotPostActionType;
import com.example.sharemebackend.hot_posts.HotPostPayload;
import com.example.sharemebackend.hot_posts.HotPostService;
import com.example.sharemebackend.mappers.*;
import com.example.sharemebackend.messaging.MessageService;
import com.example.sharemebackend.messaging.PostPayload;
import com.example.sharemebackend.notifications.payloads.LikeNotificationPayload;
import com.example.sharemebackend.notifications.payloads.SaveNotificationPayload;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PostsService {
    private final PostsMapper postsMapper;
    private final CurrentUserProvider currentUserProvider;
    private final CategoriesMapper categoriesMapper;
    private final PostSavesMapper postSavesMapper;
    private final PostLikesMapper postLikesMapper;
    private final MessageService messageService;
    private final HotPostService hotPostService;
    private final HotPostsMapper hotPostsMapper;

    public PostsService(
            PostsMapper postsMapper,
            CurrentUserProvider currentUserProvider,
            CategoriesMapper categoriesMapper,
            PostSavesMapper postSavesMapper,
            PostLikesMapper postLikesMapper,
            MessageService messageService,
            HotPostService hotPostService,
            HotPostsMapper hotPostsMapper
    ) {
        this.postsMapper = postsMapper;
        this.currentUserProvider = currentUserProvider;
        this.categoriesMapper = categoriesMapper;
        this.postSavesMapper = postSavesMapper;
        this.postLikesMapper = postLikesMapper;
        this.messageService = messageService;
        this.hotPostService = hotPostService;
        this.hotPostsMapper = hotPostsMapper;
    }

    @Transactional
    public CreatePostResponse createPost(@NonNull CreatePostRequest request) {
        CurrentUser user = currentUserProvider.getCurrentUser();
        LocalDateTime now = LocalDateTime.now();

        if (!categoryExist(request.categoryId())) {
            throw new IllegalArgumentException("Current category is not existing");
        }

        Post newPost = new Post(
                user.id(),
                request.categoryId(),
                request.title(),
                request.content(),
                PostStatus.PUBLISHED,
                0,
                0,
                now,
                now,
                now
        );

        int row = postsMapper.insert(newPost);
        if (row != 1) {
            throw new IllegalStateException("创建帖子失败");
        }
        messageService.addPostIndexRefreshMessage(new PostPayload(newPost.getId()));

        return new CreatePostResponse(
                newPost.getId(),
                newPost.getCategoryId(),
                newPost.getTitle()
        );
    }

    //分页查询posts
    public PageResponse<PostListItem> getPostsByPagination(QueryPostListRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUserOrNull();
        return getPostsByPagination(
                request,
                currentUser == null ? null : currentUser.id(),
                request.userId(),
                null
        );
    }

    public PageResponse<PostListItem> getMyPostsBySource(QueryPostListRequest request, PostListSource source) {
        return getPostsByPagination(request, currentUserProvider.getCurrentUser().id(), null, source);
    }

    private PageResponse<PostListItem> getPostsByPagination(
            QueryPostListRequest request, Long currentUserId, Long targetUserId, PostListSource source
    ) {
        Page<PostListItem> page = new Page<>(
                request.page(),
                request.size()
        );
        boolean hotOnly = source == null && request.sort() == PostListSort.HOT;
        List<PostListItem> posts = postsMapper.getPosts(page, currentUserId, targetUserId, source, hotOnly);

        return new PageResponse<>(
                posts,
                page.getSize(),
                page.getCurrent(),
                page.getTotal(),
                page.getPages()
        );
    }

    @Transactional
    public void recordPostView(long postId) {
        int rows = postsMapper.recordPostView(currentUserProvider.getCurrentUser().id(), postId);
        if (rows > 0 && !hotPostsMapper.isHotPost(postId) && postsMapper.meetsHotPostThreshold(postId)) {
            messageService.addHotPostMessage(new HotPostPayload(postId, HotPostActionType.ADD));
        }
    }

    // 查询post详情
    public PostDetailResponse getPostDetail(long postId) {
        CurrentUser currentUser = currentUserProvider.getCurrentUserOrNull();
        Long currentUserId = currentUser == null ? null : currentUser.id();
        CachedPostDetail cachedPostDetail = hotPostService.getCachedDetail(postId);

        if (cachedPostDetail != null) {
            return postsMapper.fullCachedPostDetail(cachedPostDetail, currentUserId);
        }

        return postsMapper.getPostDetail(postId, currentUserId);
    }

    // 点赞和收藏帖子
    @Transactional
    public PostSaveAndLikeResponse saveOrLike(long postId, PostActions action) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        LocalDateTime now = LocalDateTime.now();
        Post post = findPostForUpdate(postId);
        if (post == null || post.getStatus() != PostStatus.PUBLISHED) {
            throw new PostNotFoundException(postId);
        }

        long authorId = postsMapper.getUserIdByPostId(postId);

        switch (action) {
            case SAVE -> {
                PostSaves save = new PostSaves(
                        currentUser.id(),
                        postId,
                        now
                );
                postSavesMapper.insert(save);
                int updated = postsMapper.update(new LambdaUpdateWrapper<Post>()
                        .eq(Post::getId, postId)
                        .setIncrBy(Post::getSaveCount, 1)
                );
                if (updated != 1) {
                    throw new IllegalStateException("收藏失败");
                }
                messageService.addNotificationMessage(new SaveNotificationPayload(authorId, currentUser.id(), postId));
            }
            case LIKE -> {
                PostLikes like = new PostLikes(
                        currentUser.id(),
                        postId,
                        now
                );
                postLikesMapper.insert(like);
                int updated = postsMapper.update(new LambdaUpdateWrapper<Post>()
                        .eq(Post::getId, postId)
                        .setIncrBy(Post::getLikeCount, 1)
                );
                if (updated != 1) {
                    throw new IllegalStateException("点赞失败");
                }
                messageService.addNotificationMessage(new LikeNotificationPayload(authorId, currentUser.id(), postId));
            }
            default -> throw new IllegalArgumentException("错误的post 操作方式");
        }
        return new PostSaveAndLikeResponse(
                postId,
                currentUser.id(),
                now.toString()
        );
    }

    @Transactional
    public void cancelSaveOrLike(Long postId, PostActions action) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        Post post = findPostForUpdate(postId);
        if (post == null || post.getStatus() != PostStatus.PUBLISHED) {
            throw new PostNotFoundException(postId);
        }
        switch (action) {
            case LIKE -> {
                LambdaQueryWrapper<PostLikes> plWrapper = new LambdaQueryWrapper<PostLikes>()
                        .eq(PostLikes::getPostId, postId)
                        .eq(PostLikes::getUserId, currentUser.id());
                int deleted = postLikesMapper.delete(plWrapper);
                if (deleted == 1) {
                    postsMapper.update(new LambdaUpdateWrapper<Post>()
                            .eq(Post::getId, postId)
                            .setDecrBy(Post::getLikeCount, 1)
                    );
                }
            }
            case SAVE -> {
                LambdaQueryWrapper<PostSaves> psWrapper = new LambdaQueryWrapper<PostSaves>()
                        .eq(PostSaves::getPostId, postId)
                        .eq(PostSaves::getUserId, currentUser.id());
                int deleted = postSavesMapper.delete(psWrapper);
                if (deleted == 1) {
                    postsMapper.update(new LambdaUpdateWrapper<Post>()
                            .eq(Post::getId, postId)
                            .setDecrBy(Post::getSaveCount, 1)
                    );
                }
            }
            default -> throw new IllegalArgumentException("错误的post 操作方式");
        }
    }

    // 删除帖子
    @Transactional
    public Long deletePost(Long postId) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        int row = postsMapper.update(new LambdaUpdateWrapper<Post>()
                .eq(Post::getUserId, currentUser.id())
                .eq(Post::getId, postId)
                .eq(Post::getStatus, PostStatus.PUBLISHED)
                .set(Post::getStatus, PostStatus.DELETED)
        );

        if (row != 1) {
            throw new PostNotFoundException(postId);
        }

        //post向量同步
        messageService.addPostIndexRefreshMessage(new PostPayload(postId));

        if (hotPostsMapper.findExpiresAt(postId) != null) {
            messageService.addHotPostMessage(new HotPostPayload(postId, HotPostActionType.DELETE));
        }

        return postId;
    }

    // 修改帖子
    @Transactional
    public CreatePostResponse updatePost(
            @NotNull long postId,
            @NonNull CreatePostRequest request) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();

        if (!categoryExist(request.categoryId())) {
            throw new IllegalArgumentException("分类不存在或已停用");
        }

        LocalDateTime now = LocalDateTime.now();

        int updated = postsMapper.update(new LambdaUpdateWrapper<Post>()
                .eq(Post::getUserId, currentUser.id())
                .eq(Post::getId, postId)
                .eq(Post::getStatus, PostStatus.PUBLISHED)
                .set(Post::getTitle, request.title())
                .set(Post::getCategoryId, request.categoryId())
                .set(Post::getContent, request.content())
                .set(Post::getUpdatedAt, now)
        );
        if (updated != 1) {
            throw new PostNotFoundException(postId);
        }
        // 向量化通知
        messageService.addPostIndexRefreshMessage(new PostPayload(postId));
        // 如果是热门，需要同步更新redis的数据
        if(hotPostsMapper.isHotPost(postId)){
            messageService.addHotPostMessage(new HotPostPayload(postId,HotPostActionType.UPDATE));
        }

        return new CreatePostResponse(postId, request.categoryId(), request.title());
    }

    ;

    // 查询这个category是否存在
    private Boolean categoryExist(Long categoryId) {
        return categoriesMapper.exists(new LambdaQueryWrapper<Categories>()
                .eq(Categories::getId, categoryId)
                .eq(Categories::getEnabled, 1)
        );
    }

    private Boolean postExist(Long postId) {
        return postsMapper.exists(new LambdaQueryWrapper<Post>()
                .eq(Post::getId, postId)
                .eq(Post::getStatus, "PUBLISHED")
        );
    }

    private Post findPostForUpdate(long postId) {
        return postsMapper.selectOne(new LambdaQueryWrapper<Post>()
                .eq(Post::getId, postId)
                .last("FOR UPDATE"));
    }

}
