# 轻享图文 · 成员 C 开发文档

| 项目 | 内容 |
|---|---|
| 成员 | 成员 C |
| 负责模块 | 互动、关注与分发 |
| 分支 | `feat/c-login` |
| 文档版本 | v0.1（P0 准备与契约） |
| 最后更新 | 2026-11-27 |

> P0 只完成评分点拆解、契约确认、基线记录与文档骨架；业务代码、SQL 从 P1 开始。
> 全阶段 AI 交互与过程记录统一写在 [成员C-AI记录.md](成员C-AI记录.md)，不再拆多个文档。
> 测试用例、测试结果、ApiFox 证据统一写在本文件第 7 章，不单独建测试报告。

---

## 1. 模块概述

- **负责范围**：点赞、收藏、评论 / 回复、关注 / 粉丝、关注流、作者主页、我的收藏、减少推荐，以及这些动作触发的站内通知与评论治理日志。
- **不负责的范围**：文章 CRUD、状态机、审核、分类管理（B）；账号、角色、权限、用户管理、通知中心页面、日志查询页（A）；头像与正文图片落盘（B）。
- **依赖的模块 / 契约**：
  - A：`CurrentUser`、`LoginUser`、`BusinessException`、`Result`、`PageResult`、`@RequirePermission`、`CsrfInterceptor`、`NotificationService`、`OperationLogService`。
  - B：`ArticleQueryService`（详情、按作者查询、是否已发布）；P3/P4 需扩展关注流、收藏卡片、信息流排除反馈。
  - C 对外：`ArticleCountService`、`InteractionQueryService`、`NotificationService` 的调用参数。
- **对外提供的接口 / 服务**：18 个 REST 接口（见 4.1）；`ArticleCountService`、`InteractionQueryService` 供 B/A 调用；通知走 A 的 `NotificationService`。
- **对应产品文档章节**：《产品需求与业务说明书》3.4、3.5、5.7–5.10、8 中 AC-07/15/16/17/19/20/21/22；《开发规范》8.8–8.11、9.3、9.4；《接口文档》第 10–13 章；《UIUX-小红书》7.6–7.8、9.2。

## 2. 需求分析

### 2.1 用例

| 编号 | 角色 | 场景 | 前置条件 | 结果 |
|---|---|---|---|---|
| UC-C-01 | 登录用户 | 点赞 / 取消点赞 | 文章已发布 | 幂等；计数 +1 / -1；别人点赞通知作者，自己不通知 |
| UC-C-02 | 登录用户 | 收藏 / 取消收藏 / 我的收藏 | 文章已发布 | 幂等；计数正确；我的收藏按收藏时间倒序，可取消 |
| UC-C-03 | 登录用户 | 发表评论 / 回复 | 文章已发布；内容 1–500 字 | 一级评论可被回复；禁止二层以上；敏感词 400 不落库 |
| UC-C-04 | 评论作者 / 文章作者 / 审核者 | 删除 / 隐藏 / 恢复评论 | 评论存在 | 三种角色按权限成功；无权限 403；计数回退；审核者操作写日志 |
| UC-C-05 | 登录用户 | 关注 / 取关 | 目标用户存在且正常 | 不能关注自己；幂等；双方计数正确；被关注者收到通知 |
| UC-C-06 | 任意用户 | 查看作者主页 / 粉丝 / 关注列表 | 用户存在 | 只展示公开信息与已发布内容；粉丝/关注分页 |
| UC-C-07 | 登录用户 | 关注流 / 减少推荐 | 已关注作者 / 已反馈文章 | 关注流只出已关注作者的已发布内容；减少推荐只影响当前账号，可恢复 |

### 2.2 验收标准

- [ ] AC-07：减少推荐只影响当前账号信息流，其他账号不受影响；恢复后重新出现。
- [ ] AC-15：重复点赞 / 收藏计数不重复增加；取消后回退且不为负；刷新后状态保持。
- [ ] AC-16：评论与回复层级正确；文章作者 / 被回复人收到通知；自己操作自己不通知。
- [ ] AC-17：关注流只出现已关注作者的已发布内容；取关后不再出现新内容。
- [ ] AC-19：评论作者、文章作者、审核者分别删除评论，权限正确；计数回退。
- [ ] AC-20：不能关注自己，返回 400。
- [ ] AC-21：作者主页只展示公开信息与已发布内容，粉丝 / 关注 / 文章数正确。
- [ ] AC-22：评论含敏感词不展示、不计数，返回 400。
- [ ] 非功能：分页、排序、逻辑删除、自动填充符合规范；评论列表无 N+1；接口统一 `Result` 与状态码。

### 2.3 边界与不做

- 不做文章发布 / 编辑 / 审核 / 分类管理 / 用户管理 / 通知中心页面 / 日志查询页。
- 不做评论图片、评论举报、二层以上回复、通知聚合、推荐算法、WebSocket / SSE。
- 不直接写 `notification` 表，不直接改 `article.status`；通知走 `NotificationService`，计数只改 C 负责的计数列。
- 评论按 M1 约定“先发后审”：敏感词拦截 + 事后治理。

### 2.4 评分点覆盖（P0 核心产出）

| 评分点 | 分值 | C 的角色 | C 要提供的证据 | 阶段 |
|---|---|---|---|---|
| 需求分析文档 | 1 | 协作 | 本文件第 2 章用例、边界、验收标准，交 A 汇总 | P0 |
| 数据库架构设计 | 1.5 | 协作 | 5 张社交表主键 / 外键 / 唯一键 / 索引 / 约束；计数列设计 | P1 |
| 设计图绘制 | 1 | 协作 | 社交 ER 片段；点赞 / 评论 / 关注 / 关注流流程图 | P1 |
| 工程结构 | 0.5 | 主责自身 | controller / service / mapper / entity / dto / vo 分层 | P2–P5 |
| 用户权限管理 | 2 | 协作 | C 接口登录校验；`comment:manage` AOP；401 / 403 用例 | P2 / P3 |
| 内容分类管理 | 1.5 | 非主责 | 提供联调数据；验证互动不破坏分类筛选 | P4 / P5 |
| 文章内容管理 | 1.5 | 协作 | 详情互动、计数回写、关注流、减少推荐过滤 | P2 / P4 |
| 系统基础运维 | 1 | 主责自身 | 评论治理日志、统一异常、参数校验、CSRF / XSS | P3 |
| 高级数据处理 | 1 | 主责自身 | 分页、多条件筛选、逻辑删除、自动填充 | P2 / P3 |
| MP 高级特性 | 1 | 主责自身 | BaseMapper、XML 复杂查询、分页插件、MetaObjectHandler | P2 / P3 |
| SQL 专项优化 | 1 | 主责自身 | 评论列表两次查询；粉丝 / 收藏 join；EXPLAIN 截图 | P3 / P4 |
| RESTful 与联调 | 1 | 主责自身 | 18 个接口、统一 Result / 状态码、ApiFox 完整联调截图 | P2–P6 |
| 编码规范 | 1 | 主责自身 | 命名、注释、代码评审记录 | P2–P6 |
| 工程化质量 | 1 | 主责自身 | 分层清晰、职责单一、无重复代码 | P2–P5 |
| 健壮稳定性 | 1 | 主责自身 | 幂等、并发、边界、异常测试 | P2–P4 |
| AI 辅助·人脑主导 | 1 | 主责自身 | AI 记录、人工修改说明、验证结果 | 全程 |
| 过程痕迹 | 1 | 主责自身 | AI 记录、截图、每阶段 commit | 全程 |
| 结题报告 | 0.5 | 协作 | 模块功能详解、重难点、解决方案、AI 总结素材 | P6 |
| 部署与交付物 | 0.5 | 协作 | SQL 脚本、接口文档、测试报告、可启动演示 | P1 / P6 |

## 3. 数据库设计

### 3.1 表清单

| 表 | 作用 | Owner | 迁移脚本 |
|---|---|---|---|
| `article_like` | 点赞关系 | C | `sql/03_social.sql`（P1） |
| `article_favorite` | 收藏关系 | C | `sql/03_social.sql`（P1） |
| `comment` | 一级评论与回复 | C | `sql/03_social.sql`（P1） |
| `user_follow` | 关注关系 | C | `sql/03_social.sql`（P1） |
| `reader_feedback` | 减少推荐 | C | `sql/03_social.sql`（P1） |
| `article.*_count` | 点赞 / 收藏 / 评论计数 | C 写，B 只读 | `02_content.sql` 已有列 |
| `sys_user.follower_count` / `following_count` | 粉丝 / 关注计数 | C 写，A 只读 | `01_core.sql` 已有列 |

### 3.2 字段与约束（设计稿，P1 落 DDL）

| 表 | 关键字段 | 约束 |
|---|---|---|
| `article_like` | `id, user_id, article_id, create_time` | `uk_like(user_id, article_id)`；FK → `sys_user` / `article` |
| `article_favorite` | `id, user_id, article_id, create_time` | `uk_favorite(user_id, article_id)`；FK → `sys_user` / `article` |
| `comment` | `id, article_id, user_id, parent_id, content, status, deleted, create_time, update_time` | `parent_id=0` 为一级；FK → `article` / `sys_user`；`status` 1 可见 / 0 隐藏 |
| `user_follow` | `id, follower_id, followee_id, create_time` | `uk_follow(follower_id, followee_id)`；两个 FK → `sys_user` |
| `reader_feedback` | `id, user_id, article_id, create_time` | `uk_user_article(user_id, article_id)`；FK → `sys_user` / `article` |

### 3.3 索引与外键

| 名称 | 类型 | 字段 | 用途 |
|---|---|---|---|
| `uk_like` | UNIQUE | `article_like(user_id, article_id)` | 重复点赞幂等 |
| `idx_like_article` | INDEX | `article_like(article_id)` | 按文章统计 / 删除 |
| `uk_favorite` | UNIQUE | `article_favorite(user_id, article_id)` | 重复收藏幂等 |
| `idx_favorite_article` | INDEX | `article_favorite(article_id)` | 按文章统计 / 删除 |
| `idx_comment_article` | INDEX | `comment(article_id, status, create_time)` | 一级评论分页 |
| `idx_comment_parent` | INDEX | `comment(parent_id, create_time)` | 批量查回复 |
| `idx_comment_user` | INDEX | `comment(user_id)` | 用户评论治理 |
| `uk_follow` | UNIQUE | `user_follow(follower_id, followee_id)` | 重复关注幂等 |
| `idx_followee` | INDEX | `user_follow(followee_id)` | 粉丝列表 |
| `uk_user_article` | UNIQUE | `reader_feedback(user_id, article_id)` | 减少推荐幂等 |
| `fk_*` | FK | 各表 `user_id/article_id/follower_id/followee_id` | `ON DELETE RESTRICT` |

### 3.4 状态与枚举

| 枚举 | 值 | 含义 |
|---|---|---|
| `comment.status` | `VISIBLE` / `HIDDEN` | 1 可见 / 0 已隐藏 |
| `comment.deleted` | 0 / 1 | 逻辑删除，显式过滤 |
| 通知类型 | `LIKE` / `FAVORITE` / `COMMENT` / `REPLY` / `FOLLOW` | 与接口文档 1.5 一致 |

### 3.5 E-R 片段

```mermaid
erDiagram
    SYS_USER ||--o{ ARTICLE_LIKE : "user_id"
    ARTICLE ||--o{ ARTICLE_LIKE : "article_id"
    SYS_USER ||--o{ ARTICLE_FAVORITE : "user_id"
    ARTICLE ||--o{ ARTICLE_FAVORITE : "article_id"
    SYS_USER ||--o{ COMMENT : "user_id"
    ARTICLE ||--o{ COMMENT : "article_id"
    COMMENT ||--o{ COMMENT : "parent_id"
    SYS_USER ||--o{ USER_FOLLOW : "follower_id"
    SYS_USER ||--o{ USER_FOLLOW : "followee_id"
    SYS_USER ||--o{ READER_FEEDBACK : "user_id"
    ARTICLE ||--o{ READER_FEEDBACK : "article_id"
```

## 4. 接口设计

### 4.1 接口清单

| 方法 | 路径 | 登录 / 权限 | 说明 |
|---|---|---|---|
| PUT | `/api/v1/articles/{id}/like` | 登录 + CSRF | 点赞，幂等 |
| DELETE | `/api/v1/articles/{id}/like` | 登录 + CSRF | 取消点赞，幂等 |
| PUT | `/api/v1/articles/{id}/favorite` | 登录 + CSRF | 收藏，幂等 |
| DELETE | `/api/v1/articles/{id}/favorite` | 登录 + CSRF | 取消收藏，幂等 |
| GET | `/api/v1/me/favorites` | 登录 | 我的收藏分页 |
| GET | `/api/v1/articles/{id}/comments` | 公开（页面仍登录） | 一级评论分页 + 回复 |
| POST | `/api/v1/articles/{id}/comments` | 登录 + CSRF | 评论 / 回复 |
| DELETE | `/api/v1/comments/{id}` | 登录 + CSRF | 评论作者 / 文章作者 / 审核者删除 |
| GET | `/api/v1/admin/comments` | `comment:manage` | 评论治理列表 |
| PUT | `/api/v1/admin/comments/{id}/status` | `comment:manage` + CSRF | 隐藏 / 恢复 |
| PUT | `/api/v1/users/{id}/follow` | 登录 + CSRF | 关注，幂等 |
| DELETE | `/api/v1/users/{id}/follow` | 登录 + CSRF | 取关，幂等 |
| GET | `/api/v1/users/{id}/followers` | 公开 | 粉丝列表 |
| GET | `/api/v1/users/{id}/following` | 公开 | 关注列表 |
| GET | `/api/v1/users/{id}` | 公开 | 作者主页 |
| GET | `/api/v1/users/{id}/articles` | 公开 | 作者已发布内容 |
| GET | `/api/v1/articles/following` | 登录 | 关注流 |
| POST | `/api/v1/feedback` | 登录 + CSRF | 减少推荐 |
| DELETE | `/api/v1/feedback/{articleId}` | 登录 + CSRF | 恢复推荐 |

> 详细请求 / 响应、错误码在 P2–P4 实现时补齐；接口文档第 10–13 章为单一来源。

### 4.2 权限与归属

- 登录校验：`/api/v1/articles/**` 被登录拦截器整段放行，关注流与写接口必须在 Controller / Service 显式校验 `CurrentUser`，未登录 401。
- 权限码：仅评论治理需要 `comment:manage`；点赞、收藏、评论、关注、反馈登录即可。
- 资源归属：删除评论需校验“评论作者 / 文章作者 / 审核者”；关注不能指向自己；反馈只作用于当前账号。
- 越权返回：401 未登录、403 无权限、404 对象不存在、400 参数 / 业务校验失败。

## 5. 后端实现

> P0 为设计；P2–P4 实现后补“实际类与流程”和证据。

### 5.1 计划分层与类

| 层 | 类 / 文件 | 职责 |
|---|---|---|
| Entity | `ArticleLike`、`ArticleFavorite`、`Comment`、`UserFollow`、`ReaderFeedback` | 表映射 |
| Mapper | 同名 5 个 Mapper + XML | 幂等插入、分页 join、批量查回复 |
| Service | `ArticleCountService` | 只做计数原子增减 |
| Service | `InteractionService` | 点赞 / 收藏 / 取消 + 通知 |
| Service | `CommentService` | 评论树、敏感词、删除权限、治理、通知、日志 |
| Service | `FollowService` | 关注 / 取关、粉丝 / 关注列表、作者主页、关注流 |
| Service | `FeedbackService` | 减少 / 恢复推荐 |
| Service | `InteractionQueryService` | 给详情 VO 回填 `liked/favorited/followedAuthor` |
| Util | `SensitiveWordFilter` | 本地敏感词表，命中拒绝 |
| Controller | `InteractionApiController`、`CommentApiController`、`FollowApiController`、`FeedbackApiController` | JSON API |
| Page | `FollowingPageController`、`UserProfilePageController`、`FavoritesPageController`、`AdminCommentPageController` | JSP 页面 |

### 5.2 关键流程（设计）

- 点赞：校验已发布 → `INSERT IGNORE article_like` → 影响行数 1 才 `like_count + 1` → 通知作者（非自己）→ 返回最新计数。
- 取消点赞：`DELETE` → 影响行数 1 才 `like_count = GREATEST(like_count - 1, 0)`。
- 评论：校验已发布、字数、敏感词 → 校验父评论层级 → 插入 → `comment_count + 1` → 通知文章作者 / 被回复人。
- 删除评论：权限校验 → 条件更新 `deleted=1`（或隐藏）→ 计数回退 → 审核者写 `operation_log`。
- 关注：校验目标存在、非自己 → `INSERT IGNORE user_follow` → 双方计数 +1 → 通知被关注者。
- 关注流：查当前用户关注 id 集合 → 交给 B 的已发布查询 → 分页返回。
- 减少推荐：`INSERT IGNORE reader_feedback`；信息流查询排除当前用户的反馈文章。

### 5.3 事务与并发

- 写方法统一 `@Transactional(rollbackFor = Exception.class)`；关系表与计数同事务。
- 幂等靠唯一键 + 影响行数判断，不写“先查再插”。
- 计数减使用 `GREATEST(x - 1, 0)`，不读旧值再写。
- 评论删除 / 隐藏使用条件更新，避免并发重复回退。

### 5.4 异常与日志

- 统一 `BusinessException(400/401/403/404)`；失败文案面向用户，不含堆栈 / SQL。
- 审核者删除、隐藏、恢复评论写 `OperationLogService`；普通用户取消点赞 / 收藏不写业务日志。
- 不记录：CSRF token、Cookie、密码、完整堆栈。

## 6. 前端实现

> P5 实现后补页面、交互、截图；这里先锁定范围。

| 页面 / 组件 | 路径 | 说明 |
|---|---|---|
| 详情互动区 | B 的 `/articles/{id}` 与发现页弹层 | 点赞 / 收藏 / 关注 / 评论列表 / 评论输入 |
| 关注流 | `/following` | 复用信息流卡片；空态引导去发现 |
| 作者主页 | `/users/{id}` | 头像、昵称、简介、粉丝 / 关注数、关注按钮、已发布内容 |
| 我的收藏 | `/me/favorites` | 收藏卡片列表 + 取消收藏 |
| 评论治理 | `/admin/comments` | 关键词 / 状态 / 文章筛选，隐藏 / 恢复 / 删除 |

- 视觉按 `docs/UIUX-小红书.md`：白底、`#333`、品牌红、卡片无边框无阴影、评论项 padding 8。
- 点赞 / 收藏 / 关注先乐观更新，失败回滚并提示；请求未完成禁止重复点击。
- 所有 fetch 走 `QX.api`，自动带 `X-CSRF-Token`；无 JS 时内容仍可读。

## 7. 测试

### 7.1 P0 基线

| 项目 | 结果 |
|---|---|
| 命令 | `mvn -B clean test` |
| 时间 | 2026-11-27 23:40–23:41 |
| 测试类 | 14 个 |
| 用例 | 79 个，失败 0、错误 0、跳过 0 |
| 结果 | BUILD SUCCESS |

测试类清单：`PermissionAspectTest`(3)、`LoginUserTest`(3)、`ApiWriteAuthInterceptorTest`(3)、`ArticleMapperIntegrationTest`(4)、`ArticleServiceTest`(11)、`AuthServiceTest`(9)、`CategoryServiceTest`(10)、`FileStorageServiceTest`(6)、`ArticleStateMachineTest`(8)、`CoverColorUtilTest`(5)、`CsrfUtilTest`(4)、`HtmlSanitizerTest`(6)、`MediaUtilTest`(4)、`PasswordUtilTest`(3)。

### 7.2 C 模块测试计划

| 测试类（计划） | 重点 | 阶段 |
|---|---|---|
| `InteractionServiceTest` | 重复点赞 / 收藏、计数回退、通知、非已发布 404 | P2 |
| `CommentServiceTest` | 层级、字数、敏感词、三种删除权限、计数、通知 | P3 |
| `FollowServiceTest` | 关注自己、重复关注、计数、取关、关注流 | P4 |
| `FeedbackServiceTest` | 幂等、只影响当前用户 | P4 |
| `SensitiveWordFilterTest` | 命中 / 未命中 / 空白 | P3 |
| `SocialMapperIntegrationTest` | 评论列表 2 次查询、粉丝 / 收藏 join | P3 / P4 |

目标：C 至少 5–6 个测试类、25+ 用例；项目总量满足开发规范“测试类 ≥12、用例 ≥45”。

### 7.3 发现的问题

| 问题 | 根因 | 处理 | 回归 |
|---|---|---|---|
| 测试启动时 `log4j:ERROR ... \logs\qingxiang.log` | `log4j.properties` 使用绝对根路径，本机无 `\logs` 目录 | 仅告警，不影响测试结果；P0 记录，后续如需可改相对路径 | 79 个用例仍全绿 |
| `pom.xml` 本地改动 | lombok 从 1.18.34 调到 1.18.48，另有 1 行空行 | 按成员 C 决定保留；提交时在说明中记录，不混入业务逻辑 | 编译与测试通过 |

### 7.4 ApiFox 证据计划（P2 起执行）

- 集合文件：`docs/apifox/qingxiang-api.postman_collection.json`。
- 截图目录：`docs/screenshots/apifox/`，命名 `c-<模块>-<序号>-<场景>.png`。
- 必截场景：
  - 集合目录；每个接口 200 成功响应；
  - 连续两次点赞 / 收藏、连续两次取消（幂等计数对比）；
  - 空评论 / 超长 / 敏感词 400；
  - 匿名写 401；非审核者访问治理 403；不存在文章 / 评论 404；
  - 关注自己 400；关注流前后对比；减少推荐前后对比；
  - 评论治理隐藏 / 恢复后的计数与操作日志；
  - 通知列表出现点赞 / 收藏 / 评论 / 回复 / 关注记录。
- 截图要求：能看清方法、URL、HTTP 状态码、请求体、响应体；不暴露 Cookie / CSRF / 真实密码。

## 8. 联调与契约

### 8.1 P0 契约决策

| # | 契约 | 推荐方案（P0 采用） | 状态 |
|---|---|---|---|
| 1 | 关注流查询 | B 的 `ArticleQueryService` 增加 `feedByAuthors(authorIds, page, size, sort)`；C 先查关注 id | 待 P3 落地验证 |
| 2 | 我的收藏文章卡片 | B 增加 `cardsByIds(articleIds)`；C 按收藏时间排序 | 待 P2/P3 落地验证 |
| 3 | 减少推荐过滤 | B 的 `feed` 增加 `currentUserId`，用 `NOT EXISTS reader_feedback` 排除 | 待 P3/P4 落地验证 |
| 4 | 详情互动状态 | B 的 `ArticleService.detail` 调 C 的 `InteractionQueryService.fillState(vo, viewerId)`；B 增加 `authorIdOf(articleId)` | 待 P2/P3 落地验证 |
| 5 | `/api/v1/users/**` 匿名访问 | 按接口文档“公开”，A 放行 GET；写接口仍 401 | 待 A 确认落地 |
| 6 | 粉丝 / 关注列表用户信息 | C 自有只读 XML join `sys_user`，A review | 待 A review |

- 协作意向：A/B 表示可以配合（2026-11-27 成员 C 确认）。
- 共享页面钩子：B 的详情页 / 发现页 / 公共外壳由 B 合并 C 的按钮 id、脚本引入、侧栏入口。
- 共享文件：`SpringMvcConfig`、`ArticleQueryService`、`ArticleService`、`b-scripts.jspf`、`b-topbar.jspf`、`b-sidebar.jspf`、`接口文档.md`、`README.md`、`04_seed*.sql` 由 owner 合并，C 提 PR 或请 owner 代改。

### 8.2 联调记录

| 日期 | 对方 | 接口 / 事项 | 结果 |
|---|---|---|---|
| 2026-11-27 | A/B | 6 个契约方向确认 | 可以配合，具体落地在 P2–P4 验证 |

## 9. AI 使用记录

全阶段统一记录在 [成员C-AI记录.md](成员C-AI记录.md)。本文件只保留结论；prompt、AI 建议、人工修改、验证方式写在该记录文件。

| 阶段 | 主要用途 | 结论 |
|---|---|---|
| P0 | 评分表拆解、契约设计、基线记录 | 已形成 19 项评分点对照与 6 个契约决策 |

## 10. 增量记录

| 日期 | 增量 | 表 / 接口 / 页面 | 测试 | Commit |
|---|---|---|---|---|
| 2026-11-27 | P0：评分点拆解、契约确认、文档骨架 | 无代码 / SQL；仅文档 | 基线 79 用例全绿 | 由成员 C 提交后补录 |

## 11. 自评与答辩

> P6 完善；P0 先写演示主线。

### 11.1 计划亮点

- 点赞 / 收藏 / 关注全部唯一键 + 原子计数，重复点击与网络重试安全。
- 评论列表“一级分页 + 批量查回复”，避免 N+1。
- 详情互动状态由 B 调 C 的查询服务回填，边界清晰。
- 审核者评论治理与操作日志同事务，治理可追溯。

### 11.2 不足与后续

- 互动依赖 B 的详情与文章查询契约，需 P2–P4 联调确认。
- M1 不做评论图片、举报、通知聚合、推荐算法。

### 11.3 5 分钟演示步骤（计划）

1. 登录 `reader`，对已发布文章点赞、取消，重复点击展示计数不变。
2. 收藏 → 我的收藏 → 取消收藏。
3. 评论、回复、敏感词 400；分别用评论作者 / 文章作者 / 审核者删除。
4. 关注作者、取关；查看作者主页、粉丝列表；打开关注流。
5. 对一条内容“减少推荐”，刷新发现页确认消失，再恢复。
6. 打开通知列表，确认点赞 / 收藏 / 评论 / 回复 / 关注各一条。

## 12. 附录

- 分支：`feat/c-login`（当前无上游）；基线 commit：`bbfbafa`。
- 环境：Apache Maven 3.9.6；JDK 17.0.18；MySQL 9.3.0；Tomcat 9 + cargo，`http://127.0.0.1:18080/qingxiang/`。
- 数据库：`qingxiang` 现有 4 个用户、8 篇文章；已发布文章 id `4/3/2`，可用于互动测试。
- 演示账号：`reviewer / creator / reader`，密码均为 `123456`。
- `pom.xml` 本地改动：`lombok.version` 1.18.34 → 1.18.48，另增加 1 行空行（共 2 插入 1 删除）；不属于 C 业务代码，提交时单独说明。
- SQL：`sql/03_social.sql`（P1 创建）。
- 接口文档：`docs/接口文档.md` 第 10–13 章。
- 截图：`docs/screenshots/apifox/`、`docs/screenshots/sql/`、`docs/screenshots/interaction/`、`docs/screenshots/follow/`（P2 起）。
- AI 记录：`docs/成员C-AI记录.md`。
