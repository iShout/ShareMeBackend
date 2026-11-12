package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.entity.PostComments;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PostCommentsMapper extends BaseMapper<PostComments> {
    // 回复预览和展开列表共用的字段，列顺序与 ReplyRow 的构造参数一致。
    String REPLY_COLUMNS = """
            r.user_id AS userId,
            author.username AS username,
            CASE WHEN author.avatar_url IS NOT NULL
                THEN CONCAT('/user/', author.id, '/avatar')
            END AS avatar,
            r.post_id AS postId,
            r.id AS commentId,
            r.comment_content AS commentContent,
            r.reply_to_comment_id AS replyToCommentId,
            r.root_comment_id AS rootCommentId,
            target_author.nickname AS replyToNickname,
            r.created_at AS createdAt,
            """;

    // author 是回复作者，target_author 是被回复评论的作者，都是 users 表的别名。
    // 被回复的评论已删除时，保留当前回复，replyToNickname 返回 null。
    String REPLY_JOINS = """
            FROM post_comments r
            JOIN users author ON author.id = r.user_id
            LEFT JOIN post_comments reply_target
              ON reply_target.id = r.reply_to_comment_id
             AND reply_target.post_id = r.post_id
             AND reply_target.is_deleted = FALSE
            LEFT JOIN users target_author ON target_author.id = reply_target.user_id
            """;

    /**
     * 分页查指定帖子的未删除顶层评论及作者，最新的在前，同一时间按 ID 降序。
     * MyBatis-Plus 分页插件根据 page 查询当前页，并把顶层评论总数写回 page。
     */
    @Select("""
            SELECT c.user_id AS userId,
                   author.nickname AS nickname,
                   CASE WHEN author.avatar_url IS NOT NULL
                       THEN CONCAT('/user/', author.id, '/avatar')
                   END AS avatar,
                   c.post_id AS postId,
                   c.id AS commentId,
                   c.comment_content AS commentContent,
                   c.created_at AS createdAt
            FROM post_comments c
            JOIN users author ON author.id = c.user_id
            WHERE c.post_id = #{postId}
              AND c.root_comment_id IS NULL
              AND c.is_deleted = FALSE
            ORDER BY c.created_at DESC, c.id DESC
            """)
    List<TopCommentRow> selectTopComments(Page<TopCommentRow> page, @Param("postId") long postId);

    /**
     * 批量查当前页顶层评论的回复预览。rootCommentIds 需要传入非空的顶层评论 ID 列表。
     * COUNT 按顶层评论统计未删除的回复数，ROW_NUMBER 按创建时间和 ID 选出最早的一条。
     * 每条有回复的顶层评论返回一行，包含预览内容、作者信息和 replyCount。
     */
    @Select("""
            <script>
            WITH ranked_replies AS (
                SELECT id,
                       COUNT(*) OVER (PARTITION BY root_comment_id) AS reply_count,
                       ROW_NUMBER() OVER (
                           PARTITION BY root_comment_id ORDER BY created_at ASC, id ASC
                       ) AS reply_rank
                FROM post_comments
                WHERE post_id = #{postId}
                  AND is_deleted = FALSE
                  AND root_comment_id IN
                  <foreach collection="rootCommentIds" item="rootCommentId" open="(" separator="," close=")">
                      #{rootCommentId}
                  </foreach>
            )
            SELECT
            """ + REPLY_COLUMNS + """
            ranked.reply_count AS replyCount
            """ + REPLY_JOINS + """
            JOIN ranked_replies ranked ON ranked.id = r.id AND ranked.reply_rank = 1
            </script>
            """)
    List<ReplyRow> selectReplyPreviews(
            @Param("postId") long postId,
            @Param("rootCommentIds") List<Long> rootCommentIds
    );

    /**
     * 展开某条顶层评论，按 rootCommentId 分页查未删除的回复，包含回复别人的回复。
     * 排序与预览一致，最早的回复在前。回复总数由分页插件写入 page，行内 replyCount 为 null。
     */
    @Select("""
            SELECT
            """ + REPLY_COLUMNS + """
            NULL AS replyCount
            """ + REPLY_JOINS + """
            WHERE r.post_id = #{postId}
              AND r.root_comment_id = #{rootCommentId}
              AND r.is_deleted = FALSE
            ORDER BY r.created_at ASC, r.id ASC
            """)
    List<ReplyRow> selectReplies(
            Page<ReplyRow> page,
            @Param("postId") long postId,
            @Param("rootCommentId") long rootCommentId
    );

    record TopCommentRow(
            Long userId,
            String nickname,
            String avatar,
            Long postId,
            Long commentId,
            String commentContent,
            String createdAt
    ) {
    }

    record ReplyRow(
            Long userId,
            String username,
            String avatar,
            Long postId,
            Long commentId,
            String commentContent,
            Long replyToCommentId,
            Long rootCommentId,
            String replyToNickname,
            String createdAt,
            Integer replyCount
    ) {
    }
}
