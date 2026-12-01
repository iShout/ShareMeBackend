CREATE TABLE post_rag_sync
(
    post_id      BIGINT   NOT NULL,
    content_hash CHAR(64) NULL,

    PRIMARY KEY (post_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4;