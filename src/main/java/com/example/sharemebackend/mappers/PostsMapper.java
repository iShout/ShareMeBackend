package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.posts.PostDetailResponse;
import com.example.sharemebackend.dto.posts.PostListItem;
import com.example.sharemebackend.dto.posts.PostListSource;
import com.example.sharemebackend.entity.Post;
import com.example.sharemebackend.entity.User;
import com.example.sharemebackend.search.PostIndexSourceRow;
import com.example.sharemebackend.search.PostSourceRow;
import org.apache.ibatis.annotations.Insert;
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
                    CONCAT('/posts/', p.id, '/images/', cover.id) AS image,
                    u.id AS userId,
                    u.nickname AS nickname,
                    u.username AS username,
                    CASE
                        WHEN u.avatar_url IS NOT NULL
                        THEN CONCAT('/user/', u.id, '/avatar')
                        ELSE NULL
                    END AS avatar,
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
                <if test="source != null">
                    <choose>
                        <when test="source.name() == 'SAVES'">JOIN post_saves activity</when>
                        <when test="source.name() == 'LIKES'">JOIN post_likes activity</when>
                        <when test="source.name() == 'HISTORY'">JOIN post_views activity</when>
                    </choose>
                    ON activity.post_id = p.id AND activity.user_id = #{currentUserId}
                </if>
                LEFT JOIN post_images cover
                    ON cover.post_id = p.id
                   AND cover.sort_order = 1
                WHERE p.status = 'PUBLISHED'

                <if test="targetUserId != null">
                    AND p.user_id = #{targetUserId}
                </if>

                ORDER BY
                <choose>
                    <when test="source == null">p.published_at</when>
                    <when test="source.name() == 'HISTORY'">activity.viewed_at</when>
                    <otherwise>activity.created_at</otherwise>
                </choose>
                DESC, p.id DESC
            </script>
            """)
    List<PostListItem> getPosts(
            Page<PostListItem> page,
            @Param("currentUserId") Long currentUserId,
            @Param("targetUserId") Long targetUserId,
            @Param("source") PostListSource source
    );

    @Insert("""
            INSERT INTO post_views (user_id, post_id)
            SELECT #{userId}, p.id
            FROM posts p
            WHERE p.id = #{postId} AND p.status = 'PUBLISHED'
            ON DUPLICATE KEY UPDATE viewed_at = CURRENT_TIMESTAMP(3)
            """)
    void recordPostView(@Param("userId") long userId, @Param("postId") long postId);

    @Select("""
            <script>
            SELECT
            p.id AS postId,
            p.category_id AS categoryId,
            p.title AS title,
            p.content AS content,
            p.created_at AS createdAt,
            
            u.id AS userId,
            u.nickname AS nickname,
            u.username AS username,
            CASE
                WHEN u.avatar_url IS NOT NULL
                THEN CONCAT('/user/', u.id, '/avatar')
                ELSE NULL
            END AS avatar,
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
            </choose>,
            p.like_count AS likeCount,
             <choose>
                <when test="currentUserId != null">
                     EXISTS (
                        SELECT 1
                        FROM post_saves ps
                        WHERE ps.post_id = p.id
                           AND ps.user_id = #{currentUserId}
                     ) AS isSaved
                </when>
                <otherwise>
                    FALSE AS isSaved
               </otherwise>
            </choose>,
            p.save_count AS saveCount
            
            FROM posts p
            JOIN users u ON u.id = p.user_id
            WHERE p.id = #{postId}
            AND p.status = 'PUBLISHED'
            </script>
            """)
    PostDetailResponse getPostDetail(
            @Param("postId") Long postId,
            @Param("currentUserId") Long currentUserId
    );


    @Select("""
        SELECT
            p.id AS postId,
            p.title AS title,
            p.content AS content,
            p.category_id AS categoryId,
            c.name AS categoryName,
            p.status AS status
        FROM posts p
        JOIN categories c ON c.id = p.category_id
        WHERE p.id > #{afterPostId}
        ORDER BY p.id ASC
        LIMIT 100
        """)
    List<PostIndexSourceRow> findIndexSourcesAfter(
            @Param("afterPostId") long afterPostId
    );


    @Select("""
        <script>
        SELECT
            p.id AS postId,
            p.title AS title,
            p.content AS content,
            p.category_id AS categoryId,
            c.name AS categoryName
        FROM posts p
        JOIN categories c ON c.id = p.category_id
        WHERE p.status = 'PUBLISHED'
          AND p.id IN
          <foreach collection="postIds"
                   item="postId"
                   open="("
                   separator=","
                   close=")">
              #{postId}
          </foreach>
        </script>
        """)
    List<PostSourceRow> findPublishedSourcesByIds(
            @Param("postIds") List<Long> postIds
    );

    @Select("""
        SELECT
            p.id AS postId,
            p.title AS title,
            p.content AS content,
            p.category_id AS categoryId,
            c.name AS categoryName
        FROM posts p
        JOIN categories c ON c.id = p.category_id
        WHERE p.status = 'PUBLISHED'
          AND p.id = #{postId}
        """)
    PostSourceRow findPublishedSourceById(
            @Param("postId") long postId
    );

    @Select("""
            SELECT p.user_id
            FROM posts p
            WHERE p.status = 'PUBLISHED'
              AND p.id = #{postId}
            """)
    Long getUserIdByPostId(@Param("postId") long postId);
}
