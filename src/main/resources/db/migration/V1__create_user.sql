-- role 是应用账号角色，不是 MySQL 数据库账号权限。
-- 注册接口必须由服务端固定创建 USER，不能接收客户端提交的 role。
-- ADMIN 账号通过 db/manual/create_admin.sql 手工创建，不在迁移中预置管理员。
CREATE TABLE users
(
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(32)  NOT NULL COMMENT '登录用户名',
    email         VARCHAR(254) NOT NULL COMMENT '登录邮箱',
    password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
    nickname      VARCHAR(50)  NOT NULL COMMENT '展示昵称',
    avatar_url    VARCHAR(512) COMMENT '头像url',
    bio           VARCHAR(512) COMMENT '个人简介',
    status        VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT '启用状态',
    role          VARCHAR(16)  CHARACTER SET ascii COLLATE ascii_bin
        NOT NULL DEFAULT 'USER' COMMENT '账号角色：USER普通用户，ADMIN管理员',
    created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_email (email),
    CONSTRAINT ck_user_status
        CHECK (status IN ('ACTIVE', 'DISABLED')),
    CONSTRAINT ck_users_role
        CHECK (role IN ('USER', 'ADMIN'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT = '用户表';
