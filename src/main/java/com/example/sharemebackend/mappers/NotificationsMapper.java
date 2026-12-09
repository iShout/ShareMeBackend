package com.example.sharemebackend.mappers;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.sharemebackend.dto.notifications.NotificationListItem;
import com.example.sharemebackend.dto.notifications.NotificationResponse;
import com.example.sharemebackend.dto.notifications.UnreadNotificationsResponse;
import com.example.sharemebackend.entity.Notification;
import com.example.sharemebackend.notifications.NotificationTypes;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface NotificationsMapper extends BaseMapper<Notification> {
    String RESPONSE_COLUMNS = """
                   n.id AS notificationId,
                   n.recipient_id AS recipientId,
                   n.actor_id AS actorId,
                   n.notification_type AS type,
                   n.post_id AS postId,
                   actor.nickname AS actorNickname,
                   CASE WHEN actor.avatar_url IS NOT NULL
                        THEN CONCAT('/user/', actor.id, '/avatar')
                   END AS actorAvatarUrl,
                   n.comment_id AS commentId,
                   c.comment_content AS commentContent
            """;

    String RESPONSE_FROM = """
            FROM notifications n
            JOIN users actor ON actor.id = n.actor_id
            LEFT JOIN post_comments c ON c.id = n.comment_id AND c.is_deleted = FALSE
            """;

    @Select("SELECT " + RESPONSE_COLUMNS + RESPONSE_FROM
            + "WHERE n.id = #{notificationId} AND n.recipient_id = #{recipientId}")
    NotificationResponse findResponse(@Param("notificationId") long notificationId,
                                      @Param("recipientId") long recipientId);

    @Select("""
            SELECT COUNT(*) AS total,
                   COUNT(CASE WHEN notification_type = 'POST_COMMENT' THEN 1 END) AS comments,
                   COUNT(CASE WHEN notification_type IN ('POST_LIKE', 'POST_SAVE') THEN 1 END) AS likesAndSaves,
                   COUNT(CASE WHEN notification_type = 'USER_FOLLOWED' THEN 1 END) AS follows
            FROM notifications
            WHERE recipient_id = #{recipientId}
              AND read_at IS NULL
              AND actor_id != recipient_id
            """)
    UnreadNotificationsResponse countUnread(@Param("recipientId") long recipientId);

    @Select("""
            <script>
            SELECT
            """ + RESPONSE_COLUMNS + """
                   , n.created_at AS createdAt, n.read_at AS readAt
            """ + RESPONSE_FROM + """
            WHERE n.recipient_id = #{recipientId}
              AND n.actor_id != n.recipient_id
              AND n.notification_type IN
              <foreach collection="types" item="type" open="(" separator="," close=")">
                  #{type}
              </foreach>
            ORDER BY n.created_at DESC, n.id DESC
            </script>
            """)
    List<NotificationListItem> findPage(
            Page<NotificationListItem> page,
            @Param("recipientId") long recipientId,
            @Param("types") List<NotificationTypes> types
    );
}
