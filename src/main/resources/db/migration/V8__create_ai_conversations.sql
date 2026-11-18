CREATE TABLE ai_conversations
(
    id         CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    user_id    BIGINT                                         NOT NULL,
    title      VARCHAR(160)                                   NOT NULL DEFAULT '新对话',
    created_at DATETIME(3)                                    NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3)                                    NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    PRIMARY KEY (id),
    KEY idx_ai_conversations_user_activity (user_id, updated_at DESC, id),
    CONSTRAINT fk_ai_conversations_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;