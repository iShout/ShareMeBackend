package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.posts.PostListItem;
import com.example.sharemebackend.entity.Post;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PostsMapper extends BaseMapper<Post> {
    @Select("""
            <script>
                SELECT
                    p.id AS postId,
                    p.title AS title,
                    cover.storage_path AS image,
                    u.id AS userId,
                    u.nickname AS nickname,
                    u.username AS username,
                    u.avatar_url AS avatar,
                    p.like_count AS likeCount,
                  <choose>
                          <when test="currentUserId != null">
                              EXISTS (
                                  SELECT 1
                                  FROM post_likes pl
                                  WHERE pl.post_id = p.id
                                    AND pl.user_id = #{currentUserId}
                              ) AS isLiked
                          </when>
                          <otherwise>
                              FALSE AS isLiked
                          </otherwise>
                      </choose>
                FROM posts p
                JOIN users u ON u.id = p.user_id
                LEFT JOIN post_images cover
                    ON cover.post_id = p.id
                   AND cover.sort_order = 1
                WHERE p.status = 'PUBLISHED'

                <if test="targetUserId != null">
                    AND p.user_id = #{targetUserId}
                </if>

                ORDER BY p.published_at DESC, p.id DESC
            </script>
            """)
    List<PostListItem> getPosts(
            Page<PostListItem> page,
            @Param("currentUserId") Long currentUserId,
            @Param("targetUserId") Long targetUserId
    );
}
