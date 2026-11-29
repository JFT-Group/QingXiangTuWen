-- ============================================================
-- 轻享图文 · M1 模块 C（互动、关注与分发）建表
-- 执行顺序：01_core.sql -> 02_content.sql -> 03_social.sql -> 04_seed*.sql
-- 本脚本只负责 5 张社交表；不修改 A/B 的表结构与数据。
-- 注意：本脚本会删除并重建本模块 5 张表，已有数据的环境不要重跑。
-- ============================================================
SET NAMES utf8mb4;
USE qingxiang;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS reader_feedback;
DROP TABLE IF EXISTS user_follow;
DROP TABLE IF EXISTS comment;
DROP TABLE IF EXISTS article_favorite;
DROP TABLE IF EXISTS article_like;
SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- article_like 点赞关系
-- 唯一键保证重复 PUT 幂等；取消点赞物理删除行。
-- ------------------------------------------------------------
CREATE TABLE article_like (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL,
    article_id  BIGINT   NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_like (user_id, article_id),
    KEY idx_like_article (article_id),
    CONSTRAINT fk_like_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_like_article FOREIGN KEY (article_id) REFERENCES article (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '点赞关系';

-- ------------------------------------------------------------
-- article_favorite 收藏关系
-- uk_favorite 保证幂等；idx_favorite_user_time 支持“我的收藏按时间倒序”。
-- ------------------------------------------------------------
CREATE TABLE article_favorite (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL,
    article_id  BIGINT   NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_favorite (user_id, article_id),
    KEY idx_favorite_article (article_id),
    KEY idx_favorite_user_time (user_id, create_time),
    CONSTRAINT fk_favorite_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_favorite_article FOREIGN KEY (article_id) REFERENCES article (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '收藏关系';

-- ------------------------------------------------------------
-- comment 评论 / 回复
-- parent_id = 0 为一级评论；否则指向一级评论 id。
-- 只允许一层回复，层级由 Service 校验；parent_id 不建自引用外键，避免删除链路复杂。
-- 计数只统计 status = 1 AND deleted = 0 的评论。
-- ------------------------------------------------------------
CREATE TABLE comment (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    article_id  BIGINT        NOT NULL,
    user_id     BIGINT        NOT NULL,
    parent_id   BIGINT        NOT NULL DEFAULT 0 COMMENT '0 为一级评论；否则为一级评论 id',
    content     VARCHAR(1000) NOT NULL COMMENT '业务限制 1-500 字，字段留余量',
    status      TINYINT       NOT NULL DEFAULT 1 COMMENT '1 可见 / 0 已隐藏',
    deleted     TINYINT       NOT NULL DEFAULT 0 COMMENT '0 正常 / 1 已删除',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_comment_article (article_id, status, deleted, create_time),
    KEY idx_comment_parent (parent_id, create_time),
    KEY idx_comment_user (user_id),
    CONSTRAINT fk_comment_article FOREIGN KEY (article_id) REFERENCES article (id) ON DELETE RESTRICT,
    CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '评论与回复';

-- ------------------------------------------------------------
-- user_follow 关注关系
-- uk_follow 保证重复关注幂等；idx_followee 支持粉丝列表。
-- ------------------------------------------------------------
CREATE TABLE user_follow (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    follower_id BIGINT   NOT NULL COMMENT '关注者',
    followee_id BIGINT   NOT NULL COMMENT '被关注者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_follow (follower_id, followee_id),
    KEY idx_followee (followee_id),
    CONSTRAINT fk_follow_follower FOREIGN KEY (follower_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_follow_followee FOREIGN KEY (followee_id) REFERENCES sys_user (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '关注关系';

-- ------------------------------------------------------------
-- reader_feedback 减少推荐
-- 唯一键保证幂等；只影响当前用户的信息流，不改变文章状态。
-- ------------------------------------------------------------
CREATE TABLE reader_feedback (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    user_id     BIGINT   NOT NULL,
    article_id  BIGINT   NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_article (user_id, article_id),
    KEY idx_feedback_article (article_id),
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_feedback_article FOREIGN KEY (article_id) REFERENCES article (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '减少推荐';
