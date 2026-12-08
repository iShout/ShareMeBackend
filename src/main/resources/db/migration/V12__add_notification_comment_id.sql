ALTER TABLE notifications
    ADD COLUMN comment_id BIGINT NULL COMMENT '评论通知对应的评论 ID' AFTER post_id;
