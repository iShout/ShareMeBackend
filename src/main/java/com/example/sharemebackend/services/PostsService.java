package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.PageResponse;
import com.example.sharemebackend.dto.posts.CreatePostRequest;
import com.example.sharemebackend.dto.posts.CreatePostResponse;
import com.example.sharemebackend.dto.posts.PostListItem;
import com.example.sharemebackend.dto.posts.QueryPostListRequest;
import com.example.sharemebackend.entity.Categories;
import com.example.sharemebackend.entity.Post;
import com.example.sharemebackend.entity.PostStatus;
import com.example.sharemebackend.mappers.CategoriesMapper;
import com.example.sharemebackend.mappers.PostsMapper;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PostsService {
    private final PostsMapper postsMapper;
    private final CurrentUserProvider currentUserProvider;
    private final CategoriesMapper categoriesMapper;

    public PostsService(
            PostsMapper postsMapper,
            CurrentUserProvider currentUserProvider,
            CategoriesMapper categoriesMapper
    ){
        this.postsMapper = postsMapper;
        this.currentUserProvider = currentUserProvider;
        this.categoriesMapper = categoriesMapper;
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

    public PageResponse<PostListItem> getPostsByPagination(QueryPostListRequest request){
        CurrentUser currentUser = currentUserProvider.getCurrentUserOrNull();
        Page<PostListItem> page = new Page<>(
                request.page(),
                request.size()
        );
        Long targetUserId = request.userId();
        List<PostListItem> posts = postsMapper.getPosts(
                page,
                currentUser == null ? null : currentUser.id(),
                targetUserId
        );

        return new PageResponse<>(
                posts,
                page.getSize(),
                page.getCurrent(),
                page.getTotal(),
                page.getPages()
        );

    }

    private Boolean categoryExist(Long categoryId){
        return categoriesMapper.exists(new LambdaQueryWrapper<Categories>()
                .eq(Categories::getId,categoryId)
                .eq(Categories::getEnabled,1)
        );
    }
}
