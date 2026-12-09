CREATE TABLE hot_posts
(
    post_id    BIGINT      NOT NULL,
    hot_since  DATETIME(3) NOT NULL COMMENT '本轮入榜时间',
    expires_at DATETIME(3) NOT NULL COMMENT '本轮下榜时间',

    PRIMARY KEY (post_id),
    KEY idx_hot_posts_expires_at (expires_at),

    CONSTRAINT fk_hot_posts_post
        FOREIGN KEY (post_id) REFERENCES posts (id) ON DELETE CASCADE,
    CONSTRAINT ck_hot_posts_expiration
        CHECK (expires_at > hot_since)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '热门帖子表';

ALTER TABLE post_views
    ADD INDEX idx_post_views_post_time (post_id, viewed_at),
    DROP INDEX idx_post_views_post;