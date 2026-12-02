-- ============================================================
-- 分类名称复用迁移（已有库执行；幂等）
-- 软删除后允许同级同名分类重新创建。
-- ============================================================
SET NAMES utf8mb4;
USE qingxiang;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE category ADD COLUMN active_name VARCHAR(30) GENERATED ALWAYS AS (IF(deleted = 0, name, NULL)) STORED AFTER deleted',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'category'
      AND column_name = 'active_name'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) > 0,
        'ALTER TABLE category DROP INDEX uk_category_parent_name',
        'SELECT 1'
    )
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'category'
      AND index_name = 'uk_category_parent_name'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE category ADD UNIQUE KEY uk_category_parent_active_name (parent_id, active_name)',
        'SELECT 1'
    )
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'category'
      AND index_name = 'uk_category_parent_active_name'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
