CREATE TABLE post_comments
(
    id                  BIGINT      NOT NULL AUTO_INCREMENT COMMENT '评论ID',
    post_id             BIGINT      NOT NULL COMMENT '被评论的帖子id',
    user_id             BIGINT      NOT NULL COMMENT '评论人id',
    comment_content     TEXT        NOT NULL COMMENT '评论内容',
    reply_to_comment_id BIGINT COMMENT '这条评论是回复哪条的',
    root_comment_id     BIGINT COMMENT '在哪条评论下回复的',
    created_at          DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '评论创建时间',
    is_deleted          BOOLEAN     NOT NULL DEFAULT FALSE COMMENT '评论是否已删除',

    PRIMARY KEY (id),
    -- 查询某帖子的顶层评论，也可查询该帖子下某个讨论串的回复
    KEY idx_post_comments_post_root (
                                     post_id, root_comment_id, created_at DESC, id DESC
        ),
    -- 查询某条顶层评论下的全部回复
    KEY idx_post_comments_root (
                                root_comment_id, created_at DESC, id DESC
        ),
    KEY idx_post_comments_reply_to (reply_to_comment_id),
    KEY idx_post_comments_user (user_id),

    CONSTRAINT fk_post_comments_post
        FOREIGN KEY (post_id) REFERENCES posts (id)
            ON DELETE RESTRICT,
    CONSTRAINT fk_post_comments_user
        FOREIGN KEY (user_id) REFERENCES users (id)
            ON DELETE RESTRICT,
    CONSTRAINT fk_post_comments_reply_to_comments
        FOREIGN KEY (reply_to_comment_id) REFERENCES post_comments (id)
            ON DELETE RESTRICT,
    CONSTRAINT fk_post_comments_root_id
        FOREIGN KEY (root_comment_id) REFERENCES post_comments (id)
            ON DELETE RESTRICT,
    CONSTRAINT ck_post_comments_content
        CHECK ( CHAR_LENGTH(TRIM(comment_content)) > 0 ),
    -- 顶层评论两个关联字段都为空；回复两个字段都不为空
    CONSTRAINT ck_post_comments_reply_structure
        CHECK (
            (reply_to_comment_id IS NULL AND root_comment_id IS NULL)
                OR
            (reply_to_comment_id IS NOT NULL AND root_comment_id IS NOT NULL)
            )

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '帖子评论及回复表';