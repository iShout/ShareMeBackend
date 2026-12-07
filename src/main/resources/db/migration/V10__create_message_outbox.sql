CREATE TABLE message_outbox
(
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    event_type      VARCHAR(64) NOT NULL,
    payload         JSON        NOT NULL,
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    created_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    published_at    DATETIME(3) NULL,
    processed_at    DATETIME(3) NULL,

    PRIMARY KEY (id),
    KEY idx_message_outbox_pending (status, id),
    KEY idx_message_outbox_cleanup (status, processed_at, id),

    CONSTRAINT ck_message_outbox_status
        CHECK (status IN ('PENDING', 'PUBLISHED'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '消息发件箱';