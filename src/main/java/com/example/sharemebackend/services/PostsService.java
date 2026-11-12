package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.posts.*;
import com.example.sharemebackend.entity.*;
import com.example.sharemebackend.exception.PostNotFoundException;
import com.example.sharemebackend.mappers.CategoriesMapper;
import com.example.sharemebackend.mappers.PostLikesMapper;
import com.example.sharemebackend.mappers.PostSavesMapper;
import com.example.sharemebackend.mappers.PostsMapper;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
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

    public PostsService(
            PostsMapper postsMapper,
            CurrentUserProvider currentUserProvider,
            CategoriesMapper categoriesMapper,
            PostSavesMapper postSavesMapper,
            PostLikesMapper postLikesMapper
    ){
        this.postsMapper = postsMapper;
        this.currentUserProvider = currentUserProvider;
        this.categoriesMapper = categoriesMapper;
        this.postSavesMapper = postSavesMapper;
        this.postLikesMapper = postLikesMapper;
    }

    public CreatePostResponse createPost(CreatePostRequest request){
        CurrentUser user = currentUserProvider.getCurrentUser();
        LocalDateTime now = LocalDateTime.now();

        if(!categoryExist(request.categoryId())){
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

       int row =  postsMapper.insert(newPost);
        if (row != 1) {
            throw new IllegalStateException("创建帖子失败");
        }

       return new CreatePostResponse(
               newPost.getId(),
               newPost.getCategoryId(),
               newPost.getTitle()
       );
    }

    //分页查询posts
    public PageResponse<PostListItem> getPostsByPagination(QueryPostListRequest request){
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
        List<PostListItem> posts = postsMapper.getPosts(page, currentUserId, targetUserId, source);

        return new PageResponse<>(
                posts,
                page.getSize(),
                page.getCurrent(),
                page.getTotal(),
                page.getPages()
        );
    }

    public void recordPostView(long postId) {
        postsMapper.recordPostView(currentUserProvider.getCurrentUser().id(), postId);
    }

    // 查询post详情
    public PostDetailResponse getPostDetail(long postId){
        CurrentUser currentUser = currentUserProvider.getCurrentUserOrNull();
        return postsMapper.getPostDetail(postId, currentUser == null ? null : currentUser.id());
    }

    // 点赞和收藏帖子
    @Transactional
    public PostSaveAndLikeResponse saveOrLike(long postId, PostActions action){
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        LocalDateTime now = LocalDateTime.now();
        Post post = findPostForUpdate(postId);
        if (post == null || post.getStatus() != PostStatus.PUBLISHED) {
            throw new PostNotFoundException(postId);
        }
        switch (action){
            case SAVE -> {
                PostSaves save = new PostSaves(
                        currentUser.id(),
                        postId,
                        now
                );
                postSavesMapper.insert(save);
                int updated = postsMapper.update(new LambdaUpdateWrapper<Post>()
                        .eq(Post::getId,postId)
                        .setIncrBy(Post::getSaveCount,1)
                );
                if (updated != 1) {
                        throw new IllegalStateException("收藏失败");
                }
            }
            case LIKE -> {
                PostLikes like = new PostLikes(
                        currentUser.id(),
                        postId,
                        now
                );
                postLikesMapper.insert(like);
                int updated = postsMapper.update(new LambdaUpdateWrapper<Post>()
                        .eq(Post::getId,postId)
                        .setIncrBy(Post::getLikeCount,1)
                );
                if (updated != 1) {
                    throw new IllegalStateException("点赞失败");
                }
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
    public void cancelSaveOrLike(Long postId,PostActions action){
        CurrentUser currentUser = currentUserProvider.getCurrentUser();
        Post post = findPostForUpdate(postId);
        if (post == null || post.getStatus() != PostStatus.PUBLISHED) {
            throw new PostNotFoundException(postId);
        }
        switch (action){
            case LIKE -> {
                LambdaQueryWrapper<PostLikes> plWrapper = new LambdaQueryWrapper<PostLikes>()
                        .eq(PostLikes::getPostId,postId)
                        .eq(PostLikes::getUserId,currentUser.id());
                int deleted = postLikesMapper.delete(plWrapper);
                if(deleted == 1){
                    postsMapper.update(new LambdaUpdateWrapper<Post>()
                            .eq(Post::getId,postId)
                            .setDecrBy(Post::getLikeCount,1)
                    );
                }
            }
            case SAVE -> {
                LambdaQueryWrapper<PostSaves> psWrapper = new LambdaQueryWrapper<PostSaves>()
                        .eq(PostSaves::getPostId,postId)
                        .eq(PostSaves::getUserId,currentUser.id());
                int deleted = postSavesMapper.delete(psWrapper);
                if(deleted == 1){
                    postsMapper.update(new LambdaUpdateWrapper<Post>()
                            .eq(Post::getId,postId)
                            .setDecrBy(Post::getSaveCount,1)
                    );
                }
            }
            default -> throw new IllegalArgumentException("错误的post 操作方式");
        }
    }

    // 查询这个category是否存在
    private Boolean categoryExist(Long categoryId){
        return categoriesMapper.exists(new LambdaQueryWrapper<Categories>()
                .eq(Categories::getId,categoryId)
                .eq(Categories::getEnabled,1)
        );
    }

    private Boolean postExist(Long postId){
        return postsMapper.exists(new LambdaQueryWrapper<Post>()
                .eq(Post::getId,postId)
                .eq(Post::getStatus,"PUBLISHED")
        );
    }
    private Post findPostForUpdate(long postId) {
        return postsMapper.selectOne(new LambdaQueryWrapper<Post>()
                .eq(Post::getId, postId)
                .last("FOR UPDATE"));
    }

}
