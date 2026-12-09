package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.sharemebackend.entity.HotPost;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface HotPostsMapper extends BaseMapper<HotPost> {
    @Insert("""
        INSERT INTO hot_posts (post_id, hot_since, expires_at)
        VALUES (#{hotPost.postId}, #{hotPost.hotSince}, #{hotPost.expiresAt})
        ON DUPLICATE KEY UPDATE
            hot_since = IF(expires_at <= #{hotPost.hotSince}, #{hotPost.hotSince}, hot_since),
            expires_at = IF(expires_at <= #{hotPost.hotSince}, #{hotPost.expiresAt}, expires_at)
        """)
    void upsertIfExpired(@Param("hotPost") HotPost hotPost);

    @Select("SELECT expires_at FROM hot_posts WHERE post_id = #{postId}")
    LocalDateTime findExpiresAt(@Param("postId") long postId);

    @Delete("DELETE FROM hot_posts WHERE expires_at <= CURRENT_TIMESTAMP(3)")
    int deleteExpiredHotPosts();

    // 查询传入的post是否是热门帖子
    @Select("""
        SELECT EXISTS (
            SELECT 1
            FROM hot_posts
            WHERE post_id = #{postId}
              AND expires_at > CURRENT_TIMESTAMP(3)
        )
        """)
    boolean isHotPost(@Param("postId") long postId);

}
