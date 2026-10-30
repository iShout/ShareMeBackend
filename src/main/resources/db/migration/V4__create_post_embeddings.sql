CREATE TABLE post_embeddings
(
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    post_id         BIGINT       NOT NULL,
    embedding       JSON         NOT NULL COMMENT '向量数组',
    embedding_model VARCHAR(128) NOT NULL,
    dimension       INT          NOT NULL,
    content_hash    CHAR(64)     NOT NULL
        COMMENT '标题、正文和标签的SHA-256',
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),

    PRIMARY KEY (id),
    UNIQUE KEY uk_post_embeddings_post (post_id),

    CONSTRAINT fk_post_embeddings_post
        FOREIGN KEY (post_id) REFERENCES posts (id)
            ON DELETE CASCADE,

    CONSTRAINT ck_post_embeddings_dimension
        CHECK (dimension > 0),

    CONSTRAINT ck_post_embeddings_vector
        CHECK (
            JSON_TYPE(embedding) = 'ARRAY'
                AND JSON_LENGTH(embedding) = dimension
            )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '帖子向量表';