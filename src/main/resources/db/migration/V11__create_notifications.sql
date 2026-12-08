CREATE TABLE notifications
(
    id                BIGINT      NOT NULL AUTO_INCREMENT,
    event_id          BIGINT      NOT NULL COMMENT 'Outbox 事件 ID，用于消费去重',
    recipient_id      BIGINT      NOT NULL COMMENT '接收通知的用户 ID',
    actor_id          BIGINT      NOT NULL COMMENT '触发通知的用户 ID',
    notification_type VARCHAR(32) NOT NULL,
    post_id           BIGINT      NULL COMMENT '关注通知为空',
    created_at        DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    read_at           DATETIME(3) NULL COMMENT '为空表示未读',

    PRIMARY KEY (id),
    UNIQUE KEY uk_notifications_event (event_id),
    KEY idx_notifications_recipient_time (recipient_id, created_at DESC, id DESC),
    KEY idx_notifications_recipient_read (recipient_id, read_at),

    CONSTRAINT fk_notifications_recipient
        FOREIGN KEY (recipient_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_actor
        FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_notifications_type_post
        CHECK (
            (notification_type = 'USER_FOLLOWED' AND post_id IS NULL)
                OR (notification_type IN ('POST_LIKE', 'POST_SAVE', 'POST_COMMENT') AND post_id IS NOT NULL)
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '站内通知';
