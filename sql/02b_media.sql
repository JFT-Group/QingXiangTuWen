-- ============================================================
-- 轻享图文 · 媒体内容增量（幂等）
-- 已有库可重复执行；新库的 02_content.sql 已包含这些列。
-- ============================================================
SET NAMES utf8mb4;
USE qingxiang;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE article ADD COLUMN media_type VARCHAR(10) NOT NULL DEFAULT ''TEXT'' AFTER content_type',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'article'
      AND column_name = 'media_type'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE article ADD COLUMN media_urls TEXT NULL AFTER media_type',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'article'
      AND column_name = 'media_urls'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE article ADD COLUMN cover_url VARCHAR(512) NULL AFTER media_urls',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'article'
      AND column_name = 'cover_url'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
