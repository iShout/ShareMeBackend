CREATE TABLE user_follows
(
    follower_id  BIGINT      NOT NULL COMMENT '发起关注的用户ID',
    following_id BIGINT      NOT NULL COMMENT '被关注的用户ID',
    created_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    PRIMARY KEY (follower_id, following_id),

    KEY idx_user_follows_following_list (
                                         follower_id, created_at DESC, following_id DESC
        ),
    KEY idx_user_follows_follower_list (
                                        following_id, created_at DESC, follower_id DESC
        ),

    CONSTRAINT fk_user_follows_follower
        FOREIGN KEY (follower_id) REFERENCES users (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_user_follows_following
        FOREIGN KEY (following_id) REFERENCES users (id)
            ON DELETE CASCADE,

    CONSTRAINT ck_user_follows_not_self
        CHECK (follower_id <> following_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '用户关注关系表';