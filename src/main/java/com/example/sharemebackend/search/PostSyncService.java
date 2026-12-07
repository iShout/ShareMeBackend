package com.example.sharemebackend.search;

import com.example.sharemebackend.entity.Post;
import com.example.sharemebackend.entity.PostRagSync;
import com.example.sharemebackend.entity.PostStatus;
import com.example.sharemebackend.exception.PostNotFoundException;
import com.example.sharemebackend.mappers.PostRagSyncMapper;
import com.example.sharemebackend.mappers.PostsMapper;
import org.springframework.stereotype.Service;

@Service
public class PostSyncService {
    private final PostVectorService postVectorService;
    private final PostRagSyncMapper postRagSyncMapper;
    private final PostsMapper postsMapper;

    public PostSyncService(
            PostVectorService postVectorService,
            PostRagSyncMapper postRagSyncMapper,
            PostsMapper postsMapper
    ){
        this.postVectorService = postVectorService;
        this.postRagSyncMapper = postRagSyncMapper;
        this.postsMapper = postsMapper;
    }

    public void syncPostVector(Long postId){
        Post post = postsMapper.selectById(postId);
        PostSourceRow row = postsMapper.findPublishedSourceById(postId);

        if(post.getStatus() != PostStatus.PUBLISHED){
            throw new PostNotFoundException(postId);
        }
        String hash = postVectorService.fingerprint(row);

        postRagSyncMapper.saveState(postId,null);
        postVectorService.replace(row);
        postRagSyncMapper.saveState(postId,hash);
    }

    public void deletePostVector(Long postId){
        Post post = postsMapper.selectById(postId);

        if(post.getStatus() != PostStatus.DELETED){
            throw new IllegalStateException("Post还未删除");
        }

        postRagSyncMapper.saveState(postId, null);
        postVectorService.delete(postId);
        postRagSyncMapper.deleteById(postId);

    }

    public synchronized void refresh(long postId) {
        PostSourceRow source = postsMapper.findPublishedSourceById(postId);
        if (source == null) {
            postVectorService.delete(postId);
            postRagSyncMapper.deleteById(postId);
            return;
        }

        String hash = postVectorService.fingerprint(source);
        PostRagSync state = postRagSyncMapper.selectById(postId);
        if (state != null && hash.equals(state.getContentHash())) {
            return;
        }

        postRagSyncMapper.saveState(postId, null);
        postVectorService.replace(source);
        postRagSyncMapper.saveState(postId, hash);
    }
}
