CREATE TABLE post_views
(
    user_id   BIGINT      NOT NULL,
    post_id   BIGINT      NOT NULL,
    viewed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    PRIMARY KEY (user_id, post_id),
    KEY idx_post_views_user_time (user_id, viewed_at DESC, post_id DESC),
    KEY idx_post_views_post (post_id),

    CONSTRAINT fk_post_views_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_post_views_post
        FOREIGN KEY (post_id) REFERENCES posts (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '帖子浏览记录表';
