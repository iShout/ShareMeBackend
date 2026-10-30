-- 分类查询允许游客访问；新增、删除仅限 ACTIVE 状态的 ADMIN，由 Java 后端鉴权。
-- 已被帖子引用的分类禁止物理删除，保留 fk_posts_category 的 ON DELETE RESTRICT。
CREATE TABLE categories
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(50) NOT NULL COMMENT '分类名称',
    slug       VARCHAR(50) NOT NULL COMMENT '分类标识',
    sort_order INT         NOT NULL DEFAULT 0 COMMENT '分类排序',
    enabled    BOOLEAN     NOT NULL DEFAULT TRUE COMMENT '是否启用',

    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_name (name),
    UNIQUE KEY uk_categories_slug (slug)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '帖子分类表';


CREATE TABLE posts
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL COMMENT '帖子作者id',
    category_id  BIGINT       NOT NULL COMMENT '帖子分类id',
    title        VARCHAR(100) NOT NULL COMMENT '帖子title',
    content      TEXT         NOT NULL COMMENT '帖子正文',
    status       VARCHAR(16)  NOT NULL DEFAULT 'DRAFT' COMMENT '帖子状态',
    like_count   INT          NOT NULL DEFAULT 0 COMMENT '总共的点赞数',
    save_count   INT          NOT NULL DEFAULT 0 COMMENT '总共的收藏数',
    published_at DATETIME(3) COMMENT '帖子发布时间',
    created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),

    PRIMARY KEY (id),
    KEY idx_posts_feed (
                        status, published_at DESC, id DESC
        ),
    KEY idx_posts_category_feed (
                                 category_id, status, published_at DESC, id DESC
        ),
    KEY idx_posts_user (
                        user_id, created_at DESC, id DESC
        ),
    CONSTRAINT fk_posts_user
        FOREIGN KEY (user_id) REFERENCES users (id)
            ON DELETE RESTRICT,
    CONSTRAINT fk_posts_category
        FOREIGN KEY (category_id) REFERENCES categories (id)
            ON DELETE RESTRICT,
    CONSTRAINT ck_posts_status
        CHECK ( status in ('DRAFT', 'PUBLISHED', 'DELETED') ),
    CONSTRAINT ck_posts_count
        CHECK ( like_count >= 0 AND save_count >= 0),
    CONSTRAINT ck_posts_published_at
        CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '帖子表';

CREATE TABLE post_images
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    post_id      BIGINT       NOT NULL,
    storage_path VARCHAR(512) NOT NULL
        COMMENT '相对于uploads目录的路径',
    width        INT          NOT NULL,
    height       INT          NOT NULL,
    sort_order   TINYINT      NOT NULL COMMENT '图片顺序，1至9',
    created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    PRIMARY KEY (id),
    UNIQUE KEY uk_post_images_order (post_id, sort_order),

    CONSTRAINT fk_post_images_post
        FOREIGN KEY (post_id) REFERENCES posts (id)
            ON DELETE CASCADE,

    CONSTRAINT ck_post_images_order
        CHECK (sort_order BETWEEN 1 AND 9),

    CONSTRAINT ck_post_images_size
        CHECK (width > 0 AND height > 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '帖子图片表';

CREATE TABLE tags
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(50)  NOT NULL,
    slug       VARCHAR(100) NOT NULL COMMENT '标签的稳定链接标识',
    created_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    PRIMARY KEY (id),
    UNIQUE KEY uk_tags_name (name),
    UNIQUE KEY uk_tags_slug (slug)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '标签表';

CREATE TABLE post_tags
(
    post_id BIGINT NOT NULL,
    tag_id  BIGINT NOT NULL,

    PRIMARY KEY (post_id, tag_id),
    KEY idx_post_tags_tag (tag_id, post_id),

    CONSTRAINT fk_post_tags_post
        FOREIGN KEY (post_id) REFERENCES posts (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_post_tags_tag
        FOREIGN KEY (tag_id) REFERENCES tags (id)
            ON DELETE RESTRICT
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '帖子标签关系表';

INSERT INTO categories (name, slug, sort_order)
VALUES
    ('美食', 'food', 10),
    ('旅行', 'travel', 20),
    ('日常', 'daily', 30),
    ('学习', 'study', 40),
    ('宠物', 'pets', 50),
    ('其他', 'other', 99);
