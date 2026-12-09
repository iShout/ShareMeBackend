package com.example.sharemebackend.hot_posts;

import com.example.sharemebackend.dto.posts.CachedPostDetail;
import com.example.sharemebackend.entity.HotPost;
import com.example.sharemebackend.mappers.HotPostsMapper;
import com.example.sharemebackend.mappers.PostsMapper;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.core.JacksonException;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class HotPostService {
    private final HotPostsMapper hotPostsMapper;
    private final PostsMapper postsMapper;
    private static final Logger log = LoggerFactory.getLogger(HotPostService.class);
    private final JsonMapper jsonMapper;
    private final StringRedisTemplate redis;


    public HotPostService(
            HotPostsMapper hotPostsMapper,
            PostsMapper postsMapper,
            JsonMapper jsonMapper,
            StringRedisTemplate redis
    ){
        this.hotPostsMapper = hotPostsMapper;
        this.jsonMapper = jsonMapper;
        this.redis = redis;
        this.postsMapper = postsMapper;
    }

    // 根据post id 在redis里获取cached post
    public CachedPostDetail getCachedDetail(long postId) {
        try {
            String json = redis.opsForValue().get(detailKey(postId));
            return json == null ? null : jsonMapper.readValue(json, CachedPostDetail.class);
        } catch (DataAccessException | JacksonException e) {
            log.warn("读取热门帖详情缓存失败，postId={}", postId, e);
            return null;
        }
    }

    // 向redis中插入hot post。如果key已存在，会直接覆盖。
    public void cacheDetailIfHot(CachedPostDetail detail) {
        if (detail == null) {
            return;
        }
        long postId = detail.postId();

        LocalDateTime expiresAt = hotPostsMapper.findExpiresAt(postId);
        if (expiresAt == null) {
            return;
        }

        long ttlSeconds = Duration.between(LocalDateTime.now(), expiresAt).toSeconds();
        if (ttlSeconds <= 0) {
            return;
        }

        String json = jsonMapper.writeValueAsString(detail);
        redis.opsForValue().set(detailKey(postId), json, Duration.ofSeconds(ttlSeconds));
    }

    public void addHotPostRecord(long postId) {
        LocalDateTime now = LocalDateTime.now();
        HotPost hotPost = new HotPost(postId, now, now.plusHours(72));
        hotPostsMapper.upsertIfExpired(hotPost);
        CachedPostDetail cachedDetail = postsMapper.getCachedPostFields(postId);
        if (cachedDetail == null) {
            hotPostsMapper.deleteById(postId);
            return;
        }
        try {
            cacheDetailIfHot(cachedDetail);
        } catch (DataAccessException | JacksonException e) {
            log.warn("热门帖详情预热失败，postId={}", postId, e);
        }
    }

    // 检查post是否热门，如果是就加入hot posts
    public void addHotIfChecked(long postId) {
        if (!hotPostsMapper.isHotPost(postId) && postsMapper.meetsHotPostThreshold(postId)) {
            addHotPostRecord(postId);
        }
    }

    public void removeHotPost(long postId) {
        hotPostsMapper.deleteById(postId);
        redis.delete(detailKey(postId));
    }

    @Scheduled(fixedDelay = 3_600_000)
    public void cleanExpiredHotPosts() {
        hotPostsMapper.deleteExpiredHotPosts();
    }

    private String detailKey(long postId) {
        return "shareme:post:detail:" + postId;
    }
}
