# 轻享图文 · 成员开发文档（成员 B）

| 项目 | 内容 |
|---|---|
| 成员 | 成员 B |
| 负责模块 | 内容、分类与审核 |
| 工作分支 | `feat/b-review-category` |
| 集成基线 | 三模块整合后的最新 `main` |
| 最后更新 | 2026-12-02 |

## 1. 模块范围

### 1.1 负责内容

- 文章草稿、编辑、删除、提交审核、撤回。
- 信息流、搜索、详情、我的内容。
- 文本、图片 1–9 张、视频 1 个三种内容形态。
- 分类树、分类新增、改名、排序、启停、删除约束。
- 审核队列、审核详情、通过、驳回、批量审核、下架、重新上架。
- 审核结果站内通知和操作日志。

### 1.2 不负责内容

- 登录、注册、RBAC、账号中心：模块 A。
- 点赞、收藏、评论、关注、减少推荐：模块 C。
- 标签、RAG、模板、举报、邮件：后续增强。

### 1.3 与其他模块的边界

- A：`LoginUser`、`CurrentUser`、`@RequirePermission`、`NotificationService`、`OperationLogService`。
- C：`InteractionQueryService` 负责详情互动状态回填；B 不直接维护 C 的互动表。
- B 不直接修改 A 的账号中心页面、资料接口或 A 的测试。

## 2. 角色与权限

| 能力 | READER | CREATOR | REVIEWER |
|---|---:|---:|---:|
| 浏览、搜索、详情 | 是 | 是 | 是 |
| 创建/编辑/删除自己的内容 | 否 | 是 | 是 |
| 提交/撤回审核 | 否 | 是 | 是 |
| 审核、批量审核、上下架 | 否 | 否 | 是 |
| 分类管理 | 否 | 否 | 是 |

权限以 `sql/05_creator_permissions.sql` 为准：

- READER 严格只读。
- CREATOR 和 REVIEWER 拥有 `article:create/update/delete/submit`。
- REVIEWER 额外拥有 `article:review/batch/unpublish` 与 `category:manage`。
- 审核者不能审核自己的内容。

## 3. 数据库

### 3.1 表

- `category`：多级分类树，最多 5 层。
- `article`：文章、状态、媒体字段、互动计数只读副本。
- `article_review`：审核流水，只追加。

### 3.2 分类名称复用

软删除分类不能继续占用同级名称。分类表使用生成列：

```sql
active_name VARCHAR(30) GENERATED ALWAYS AS (IF(deleted = 0, name, NULL)) STORED
UNIQUE KEY uk_category_parent_active_name (parent_id, active_name)
```

这样：

- 未删除分类的同级名称仍唯一。
- 已删除分类的 `active_name` 为 `NULL`，MySQL 唯一键允许多个 `NULL`。
- 删除后可以重新创建同名分类。

已有库执行：

```bash
mysql -u root -p --default-character-set=utf8mb4 < sql/02c_category_reuse.sql
```

### 3.3 媒体字段

- `media_type`：`TEXT` / `IMAGE` / `VIDEO`。
- `media_urls`：JSON 数组。
- `cover_url`：图片帖第一张；文本、视频为空。

`sql/02b_media.sql` 已改为幂等脚本，可重复执行；新库由 `02_content.sql` 直接创建这些列。

### 3.4 初始化顺序

```bash
mysql -u root -p --default-character-set=utf8mb4 < sql/01_core.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/02_content.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/03_social.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/04_seed.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/04_seed_b.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/05_creator_permissions.sql
```

已有库升级媒体字段和分类索引：

```bash
mysql -u root -p --default-character-set=utf8mb4 < sql/02b_media.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/02c_category_reuse.sql
```

## 4. 接口

### 4.1 文章

| 方法 | 路径 | 权限 |
|---|---|---|
| GET | `/api/v1/articles` | 公开 |
| GET | `/api/v1/articles/{id}` | 公开；非公开仅作者/审核者 |
| POST | `/api/v1/articles` | `article:create` |
| PUT | `/api/v1/articles/{id}` | `article:update` |
| DELETE | `/api/v1/articles/{id}` | `article:delete` |
| POST | `/api/v1/articles/{id}/submit` | `article:submit` |
| POST | `/api/v1/articles/{id}/withdraw` | `article:submit` |

分类在草稿阶段可空；提交审核前必须是启用的末级分类。

### 4.2 分类

| 方法 | 路径 | 权限 |
|---|---|---|
| GET | `/api/v1/categories/tree` | 公开 |
| POST | `/api/v1/admin/categories` | `category:manage` |
| PUT | `/api/v1/admin/categories/{id}` | `category:manage` |
| PUT | `/api/v1/admin/categories/{id}/status` | `category:manage` |
| DELETE | `/api/v1/admin/categories/{id}` | `category:manage` |
| POST | `/api/v1/admin/categories/{id}/move` | `category:manage` |

### 4.3 审核

| 方法 | 路径 | 权限 |
|---|---|---|
| GET | `/api/v1/reviews` | `article:review` |
| GET | `/api/v1/reviews/{id}` | `article:review` |
| POST | `/api/v1/reviews/{id}/approve` | `article:review` |
| POST | `/api/v1/reviews/{id}/reject` | `article:review` |
| POST | `/api/v1/reviews/batch` | `article:batch` |
| POST | `/api/v1/admin/articles/{id}/unpublish` | `article:unpublish` |
| POST | `/api/v1/admin/articles/{id}/republish` | `article:unpublish` |

批量审核逐条使用独立事务，返回 `successCount/failCount/failures`。失败项状态不变。

### 4.4 文件

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/files/avatar` | 头像，≤2MB |
| POST | `/api/v1/files/media?kind=image` | 图片，≤5MB |
| POST | `/api/v1/files/media?kind=video` | 视频，≤200MB |
| GET | `/api/v1/files/{yyyy}/{MM}/{name}` | 访问已上传文件 |

## 5. 页面

| 页面 | 路径 |
|---|---|
| 发现/搜索 | `/discover` |
| 文章详情 | `/articles/{id}` |
| 我的内容 | `/creator/mine` |
| 新建/编辑 | `/creator/articles/new`、`/creator/articles/{id}/edit` |
| 审核工作台 | `/admin/reviews` |
| 分类管理 | `/admin/categories` |

## 6. 状态机与并发

文章状态：

- `DRAFT=0`
- `PENDING=1`
- `PUBLISHED=2`
- `REJECTED=3`
- `UNPUBLISHED=4`

审核动作使用条件更新：

```text
WHERE id = ? AND status = expectedStatus AND deleted = 0
```

影响行数为 0 时返回 409。批量审核每个 id 独立事务，一条失败不影响其他条。

## 7. 测试

### 7.1 覆盖点

- 文章合法/非法状态流转。
- 重复审核 409。
- 批量 2 成功 1 失败。
- 审核者不能审核自己的内容。
- 分类层级、末级、删除和停用约束。
- 分类软删除后名称可复用。
- 媒体 URL 类型和数量校验。
- 上传大小、类型、magic bytes 与路径穿越。
- 匿名写接口 401，越权 403。
- 集成测试不依赖固定文章标题、昵称或用户自增 id。

### 7.2 命令

```bash
mvn -B clean test
mvn -B -Dmaven.test.skip=true clean package
```

## 8. 已知限制

- 视频目前只校验文件头和容器类型，不做转码。
- 时间字段 JSON 时区格式与接口文档示例可能略有差异。
- 标签、RAG、模板、举报和邮件通知不在当前切片。

## 9. AI 使用记录

| 日期 | 用途 | 结果 | 验证 |
|---|---|---|---|
| 2026-12-02 | 同步三模块主线与 issue 修复 | 审核台、分类管理、SQL 幂等、种子用户 id、测试去固定数据 | 构建、SQL、API、页面回归 |
