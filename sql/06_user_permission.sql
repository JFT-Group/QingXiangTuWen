-- ============================================================
-- 动态权限：user_permission（每个账号独立持有权限码）
-- 依赖：01_core → 04_seed → 05_creator_permissions
-- 语义：
--   * 鉴权只认 user_permission，不再按 role_id 取权限；
--   * sys_role + sys_permission 退化为「初始模板 + 展示标签」，
--     新建账号时按模板复制一份，之后由审核者逐条授予 / 撤销；
--   * READER 模板为空集 = 权限最小的一方（浏览/互动不设码，见产品文档 2.3）。
-- 可重复执行：建表 IF NOT EXISTS，回填 INSERT IGNORE。
-- ============================================================
SET NAMES utf8mb4;
USE qingxiang;

CREATE TABLE IF NOT EXISTS user_permission (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    user_id     BIGINT      NOT NULL,
    code        VARCHAR(50) NOT NULL COMMENT '如 article:review',
    granted_by  BIGINT      NULL COMMENT '授予人；系统/种子为空',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_code (user_id, code),
    KEY idx_user_permission_code (code),
    KEY idx_user_permission_grantor (granted_by),
    CONSTRAINT fk_up_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_up_grantor FOREIGN KEY (granted_by) REFERENCES sys_user (id) ON DELETE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '账号权限（动态授予）';

-- 停用理由：登录被拒时原样提示（BR-03 停用必须填理由）
SET @col_exists := (SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = 'qingxiang'
                      AND TABLE_NAME = 'sys_user'
                      AND COLUMN_NAME = 'status_reason');
SET @ddl := IF(@col_exists = 0,
               'ALTER TABLE sys_user ADD COLUMN status_reason VARCHAR(200) NULL COMMENT ''停用理由'' AFTER status',
               'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 存量账号按当前角色模板回填，保证升级后行为不变
INSERT IGNORE INTO user_permission (user_id, code, granted_by)
SELECT u.id, p.code, NULL
FROM sys_user u
         JOIN sys_permission p ON p.role_id = u.role_id
WHERE u.deleted = 0;
