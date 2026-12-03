# 轻享图文 · 成员 C 开发文档

| 项目 | 内容 |
|---|---|
| 成员 | 成员 C |
| 负责模块 | 互动、关注与分发 |
| 分支 | `feat/c-login` |
| 文档版本 | v0.8（P5 走查确认） |
| 最后更新 | 2026-11-28 |

> P0 只完成评分点拆解、契约确认、基线记录与文档骨架；业务代码、SQL 从 P1 开始。
> 全阶段 AI 交互与过程记录统一写在 [成员C-AI记录.md](../其他/成员C-AI记录.md)，不再拆多个文档。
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

### 3.2 字段与约束（已落 DDL）

| 表 | 字段（类型 / 默认） | 约束 |
|---|---|---|
| `article_like` | `id BIGINT PK AI`、`user_id BIGINT`、`article_id BIGINT`、`create_time DATETIME DEFAULT CURRENT_TIMESTAMP` | `uk_like(user_id, article_id)`；`idx_like_article(article_id)`；FK → `sys_user` / `article`，`RESTRICT` |
| `article_favorite` | `id BIGINT PK AI`、`user_id BIGINT`、`article_id BIGINT`、`create_time DATETIME DEFAULT CURRENT_TIMESTAMP` | `uk_favorite(user_id, article_id)`；`idx_favorite_article`；`idx_favorite_user_time(user_id, create_time)`；FK → `sys_user` / `article` |
| `comment` | `id BIGINT PK AI`、`article_id BIGINT`、`user_id BIGINT`、`parent_id BIGINT DEFAULT 0`、`content VARCHAR(1000)`、`status TINYINT DEFAULT 1`、`deleted TINYINT DEFAULT 0`、`create_time`、`update_time` | `parent_id=0` 为一级；FK → `article` / `sys_user`；`status` 1 可见 / 0 隐藏；业务限制 1–500 字 |
| `user_follow` | `id BIGINT PK AI`、`follower_id BIGINT`、`followee_id BIGINT`、`create_time DATETIME DEFAULT CURRENT_TIMESTAMP` | `uk_follow(follower_id, followee_id)`；`idx_followee(followee_id)`；两个 FK → `sys_user` |
| `reader_feedback` | `id BIGINT PK AI`、`user_id BIGINT`、`article_id BIGINT`、`create_time DATETIME DEFAULT CURRENT_TIMESTAMP` | `uk_user_article(user_id, article_id)`；`idx_feedback_article(article_id)`；FK → `sys_user` / `article` |

### 3.3 索引与外键

| 名称 | 类型 | 字段 | 用途 |
|---|---|---|---|
| `uk_like` | UNIQUE | `article_like(user_id, article_id)` | 重复点赞幂等 |
| `idx_like_article` | INDEX | `article_like(article_id)` | 按文章统计 / FK |
| `uk_favorite` | UNIQUE | `article_favorite(user_id, article_id)` | 重复收藏幂等 |
| `idx_favorite_article` | INDEX | `article_favorite(article_id)` | 按文章统计 / FK |
| `idx_favorite_user_time` | INDEX | `article_favorite(user_id, create_time)` | 我的收藏按时间倒序，避免 filesort |
| `idx_comment_article` | INDEX | `comment(article_id, status, deleted, create_time)` | 一级评论分页；比规范多 `deleted`，贴合可见未删过滤 |
| `idx_comment_parent` | INDEX | `comment(parent_id, create_time)` | 批量查回复 |
| `idx_comment_user` | INDEX | `comment(user_id)` | 用户评论治理 |
| `uk_follow` | UNIQUE | `user_follow(follower_id, followee_id)` | 重复关注幂等 / 关注列表 |
| `idx_followee` | INDEX | `user_follow(followee_id)` | 粉丝列表 |
| `uk_user_article` | UNIQUE | `reader_feedback(user_id, article_id)` | 减少推荐幂等 |
| `idx_feedback_article` | INDEX | `reader_feedback(article_id)` | 文章删除约束 / 排查 |
| `fk_like_user` / `fk_like_article` | FK | `article_like` | `ON DELETE RESTRICT` |
| `fk_favorite_user` / `fk_favorite_article` | FK | `article_favorite` | `ON DELETE RESTRICT` |
| `fk_comment_article` / `fk_comment_user` | FK | `comment` | `ON DELETE RESTRICT` |
| `fk_follow_follower` / `fk_follow_followee` | FK | `user_follow` | `ON DELETE RESTRICT` |
| `fk_feedback_user` / `fk_feedback_article` | FK | `reader_feedback` | `ON DELETE RESTRICT` |

> `comment.parent_id` 不建自引用外键，避免删除链路与层级校验耦合；一层回复由 Service 校验。

### 3.4 状态与枚举

| 枚举 | 值 | 含义 |
|---|---|---|
| `comment.status` | `VISIBLE` / `HIDDEN` | 1 可见 / 0 已隐藏 |
| `comment.deleted` | 0 / 1 | 逻辑删除，显式过滤 |
| 通知类型 | `LIKE` / `FAVORITE` / `COMMENT` / `REPLY` / `FOLLOW` | 与接口文档 1.5 一致 |

### 3.5 设计图

> 图片统一放在 `docs/screenshots/c/`。

#### 3.5.1 模块分层

![模块分层图](../screenshots/c/p1-arch-module.png)

#### 3.5.2 社交 E-R

![社交 E-R 图](../screenshots/c/p1-er-social.png)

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
| GET | `/api/v1/notifications` | 登录 | 我的通知分页（C 代改 A） |
| GET | `/api/v1/notifications/unread-count` | 登录 | 未读数（C 代改 A） |
| PUT | `/api/v1/notifications/{id}/read` | 登录 + CSRF | 单条已读（C 代改 A） |
| PUT | `/api/v1/notifications/read-all` | 登录 + CSRF | 全部已读（C 代改 A） |

> 详细请求 / 响应、错误码在 P2–P4 实现时补齐；接口文档第 10–13 章为单一来源。

#### P2 响应示例

```json
PUT /articles/4/like      -> {"liked": true, "likeCount": 13}
DELETE /articles/4/like   -> {"liked": false, "likeCount": 12}
PUT /articles/4/favorite  -> {"favorited": true, "favoriteCount": 4}
GET /me/favorites         -> {"list": [], "total": 0, "page": 1, "size": 10}
```

#### P3 响应示例

```json
POST /articles/4/comments -> {"id": 100, "content": "写得很清楚", "parentId": 0, "replies": []}
GET /articles/4/comments  -> {"list": [{"id": 100, "replies": []}], "total": 1, "page": 1, "size": 10}
DELETE /comments/100      -> null
PUT /admin/comments/100/status -> {"id": 100, "status": "HIDDEN"}
```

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

> P2 已实现：`ArticleLike`、`ArticleFavorite`、`ArticleCountService`、`InteractionService`、`InteractionQueryService`、`InteractionApiController`。
> P3 已实现：`Comment`、`CommentMapper`、`CommentService`、`SensitiveWordFilter`、`CommentApiController`。
> P4 已实现：`UserFollow`、`ReaderFeedback`、`FollowService`、`FeedbackService`、`FollowApiController`、`FeedbackApiController`；页面在 P5。

### 5.2 关键流程（设计）

- 点赞：校验已发布 → `INSERT IGNORE article_like` → 影响行数 1 才 `like_count + 1` → 通知作者（非自己）→ 返回最新计数。
- 取消点赞：`DELETE` → 影响行数 1 才 `like_count = GREATEST(like_count - 1, 0)`。
- 评论：校验已发布、字数、敏感词 → 校验父评论层级 → 插入 → `comment_count + 1` → 通知文章作者 / 被回复人。
- 删除评论：权限校验 → 条件更新 `deleted=1`（或隐藏）→ 计数回退 → 审核者写 `operation_log`。
- 关注：校验目标存在、非自己 → `INSERT IGNORE user_follow` → 双方计数 +1 → 通知被关注者。
- 关注流：查当前用户关注 id 集合 → 交给 B 的已发布查询 → 分页返回。
- 减少推荐：`INSERT IGNORE reader_feedback`；信息流查询排除当前用户的反馈文章。

#### 5.2.1 点赞 / 收藏

![点赞 / 收藏流程](../screenshots/c/p1-flow-like.png)

#### 5.2.2 评论 / 回复

![评论 / 回复流程](../screenshots/c/p1-flow-comment.png)

#### 5.2.3 关注 / 取关

![关注 / 取关流程](../screenshots/c/p1-flow-follow.png)

#### 5.2.4 关注流 / 减少推荐

![关注流 / 减少推荐流程](../screenshots/c/p1-flow-feed-feedback.png)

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

**P5 已实现文件**

| 类型 | 文件 |
|---|---|
| 页面控制器 | `FollowingPageController`、`UserProfilePageController`、`FavoritesPageController`、`AdminCommentPageController` |
| JSP | `following.jsp`、`user-profile.jsp`、`favorites.jsp`、`admin-comments.jsp`、`common/s-card.jspf` |
| 样式 | `static/css/social.css` |
| 脚本 | `static/js/interaction.js`、`follow.js`、`favorites.js`、`social-admin.js` |

**P5 走查修正（C）**

| 类型 | 文件 / 内容 |
|---|---|
| 作者主页 | `GET /users/{id}?tab=followers|following` 直达对应 Tab；`follow.js` 读取 `data-initial-tab` 自动加载 |
| 用户行 | `UserSummaryVO` 增加 `username`；粉丝/关注列表显示头像、昵称、`@username · ID`，整行跳 `/users/{id}` |
| 账号中心 | `me.jsp` 三个统计改为链接：粉丝 → `?tab=followers`、关注 → `?tab=following`、未读通知 → `/notifications`（A 页面，仅最小补丁，请 A review） |

**通知读取（C 代改 A，单独提交）**

| 类型 | 文件 / 内容 |
|---|---|
| 接口 | `GET /api/v1/notifications`、`GET /api/v1/notifications/unread-count`、`PUT /api/v1/notifications/{id}/read`、`PUT /api/v1/notifications/read-all` |
| 后端 | `NotificationVO`、`NotificationMapper` + XML、`NotificationService` 列表/未读/已读、`NotificationApiController`、`NotificationPageController` |
| 页面 | `notifications.jsp`、`static/js/notifications.js`、`social.css` 通知样式、侧栏“通知”入口 |
| 跳转 | ARTICLE → `/articles/{targetId}`；COMMENT / REPLY → 关联文章；FOLLOW → 触发人主页 |


**B 侧最小 hook**

- `article-detail.jsp`：文章/作者 data 属性、关注按钮、评论容器、操作条、减少推荐、脚本与样式。
- `discover.jsp`：卡片作者链接、卡片减少推荐、弹层关注/评论/操作条、`interaction.js`。
- `feed.js`：填充弹层后同步 author id、关注状态、互动状态，并派发 `qx:detail`。
- `b-topbar.jspf`、`b-sidebar.jspf`、`b-mobile-nav.jspf`：关注、我的收藏入口。

**交互与状态**

- 点赞 / 收藏 / 关注：乐观更新，失败回滚并 toast。
- 评论：一级评论 + 回复、删除、空态、加载态；发布后刷新评论与计数。
- 作者主页：作品 / 粉丝 / 关注三个 Tab；粉丝/关注列表懒加载并带关注按钮。
- 评论治理：关键词/状态/文章筛选，隐藏/恢复/删除。
- 响应式：1440 / 768 / 390 三档；移动端卡片操作按钮常显。

- 视觉按 `docs/设计/UIUX-小红书.md`：白底、`#333`、品牌红、卡片无边框无阴影、评论项 padding 8。
- 所有 fetch 走 `QX.api`，自动带 `X-CSRF-Token`；无 JS 时页面内容仍可读。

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

### 7.2 C 模块测试（P3 已完成）

| 测试类 | 用例 | 重点 | 结果 |
|---|---|---|---|
| `InteractionServiceTest` | 10 | 重复点赞 / 收藏、计数回退、通知、404 | PASS |
| `InteractionQueryServiceTest` | 4 | 详情 `liked/favorited/followedAuthor` 回填、自己看自己不查关注 | PASS |
| `ArticleLikeMapperIntegrationTest` | 2 | `INSERT IGNORE` + 唯一键幂等 | PASS |
| `ArticleCountServiceTest` | 3 | 点赞 / 收藏 / 评论计数回滚 | PASS |
| `CommentServiceTest` | 16 | 字数、敏感词、层级、三种删除权限、计数、通知、治理 | PASS |
| `CommentMapperIntegrationTest` | 3 | 一级分页 + 批量回复、治理筛选、连带删除 | PASS |
| `SensitiveWordFilterTest` | 4 | 命中 / 空白 / 绕过 | PASS |
| `FollowServiceTest` | 8 | 关注自己、目标不存在、幂等、计数、通知、关注流 | PASS |
| `FeedbackServiceTest` | 3 | 已发布校验、减少推荐、取消 | PASS |
| `UserFollowMapperIntegrationTest` | 2 | 唯一键幂等、粉丝/关注 join、计数 | PASS |
| `NotificationServiceTest` | 9 | 通知跳转地址、评论回落、类型筛选、未读数、已读 404、全部已读、自己操作不发通知 | PASS |

全量：25 个测试类、143 个用例，失败 0、错误 0。

### 7.3 发现的问题

| 问题 | 根因 | 处理 | 回归 |
|---|---|---|---|
| 测试启动时 `log4j:ERROR ... \logs\qingxiang.log` | `log4j.properties` 使用绝对根路径，本机无 `\logs` 目录 | 仅告警，不影响测试结果；P0 记录，后续如需可改相对路径 | 119 个用例仍全绿 |
| `pom.xml` 本地改动 | lombok 从 1.18.34 调到 1.18.48，另有 1 行空行 | 按成员 C 决定保留；提交时在说明中记录，不混入业务逻辑 | 编译与测试通过 |
| `GET /api/v1/notifications` 返回 404 | A 的通知列表 Controller 尚未实现 | P5 走查时由 C 代改读取接口与 `/notifications` 页面，单独提交并注明“C 代改，A review” | `NotificationServiceTest` 9 用例通过 |
| 收藏页「取消收藏」乱码 | `s-card.jspf` 缺少 `pageEncoding`，静态包含时按 ISO-8859-1 解码 | 文件末尾补 `<%@ page pageEncoding="UTF-8" %>` | 页面显示「取消收藏」「未分类」 |
| 社交按钮文字深灰看不见 | `b.css` 的 `.qx-app button` 比单类选择器更具体，覆盖了白色 / 12px | 给 `.s-card-remove`、`.s-card-more`、`.s-follow-btn`、`.s-danger` 加 `.qx-app` 前缀，不改 `b.css` | 计算样式恢复白字 12px |
| 详情页关注状态永远「未关注」 | `InteractionQueryServiceImpl` 只回填 liked/favorited，未给 `followedAuthor` 赋值 | 注入 `UserFollowMapper`，在 `fillState` 回填关注状态；补 2 个用例 | 关注后详情 `followedAuthor=true` |
| 自己的文章也显示关注按钮 | 详情页和发现弹层无条件渲染关注按钮 | 详情页用 `c:if` 隐藏；`feed.js` 用 `data-user-id` 判断自己并隐藏 | creator 看自己文章无关注按钮 |

### 7.4 ApiFox 项目结构与证据（P2）

- 项目名：`轻享图文 API`
- 环境：`本地`，baseUrl `http://localhost:8080/qingxiang_war_exploded`（IDEA exploded；cargo 部署则是 `http://127.0.0.1:18080/qingxiang`）
- 根目录：`接口`
- 集合导出：`docs/apifox/qingxiang-api.postman_collection.json`
- 登录后从响应 `data.csrfToken` 取 token；所有 `PUT/DELETE` 请求加 Header `X-CSRF-Token: {{csrfToken}}`，否则 403。Cookie 由 ApiFox 自动保存。

| 目录 | 接口名（方法 + 名称） |
|---|---|
| 公共前置 (2) | `POST reader 登录`、`POST creator 登录` |
| C-点赞收藏 (8) | `PUT 阅读者-点赞成功`、`PUT 阅读者-重复点赞`、`DELETE 阅读者-取消点赞`、`DELETE 阅读者-重复取消点赞`、`PUT 阅读者-收藏成功`、`PUT 阅读者-重复收藏`、`DELETE 阅读者-取消收藏`、`DELETE 阅读者-重复取消收藏` |
| C-权限与异常 (4) | `未登录-点赞 401`、`未登录-收藏 401`、`不存在文章-点赞 404`、`不存在文章-收藏 404` |
| C-我的收藏 (2) | `GET 阅读者-我的收藏`、`GET 阅读者-取消后收藏列表` |
| C-详情互动 (2) | `GET 阅读者-点赞后详情`、`GET 阅读者-收藏后详情` |
| C-通知验证 (1) | `GET creator-通知列表` |

> A 的 `/api/v1/notifications` 在 P2 实测 404（Controller 未实现）；P5 已由 C 代改补齐读取接口，单独提交并请 A review。

截图统一放 `docs/screenshots/c/`，命名：

| 截图 | 对应场景 |
|---|---|
| `p2-api-like-200.png` | 点赞成功 |
| `p2-api-like-idempotent.png` | 重复点赞，计数不变 |
| `p2-api-like-cancel-idempotent.png` | 连续取消点赞 |
| `p2-api-favorite-200.png` | 收藏成功 |
| `p2-api-favorite-idempotent.png` | 重复收藏，计数不变 |
| `p2-api-favorite-cancel-idempotent.png` | 连续取消收藏 |
| `p2-api-401.png` | 未登录点赞 / 收藏 |
| `p2-api-404.png` | 不存在文章 |
| `p2-api-favorites.png` | 我的收藏 |
| `p2-api-favorites-after-cancel.png` | 取消后收藏列表 |
| `p2-api-detail-liked.png` | 详情 `liked=true` |
| `p2-db-notification.png` | DB 查询 notification，确认 LIKE / FAVORITE |

最低要求：`like-200`、`like-idempotent`、`like-cancel-idempotent`、`favorite-200`、`favorite-idempotent`、`401`、`404`、`favorites` 共 8 张；其余可选。
截图要求：能看清方法、URL、HTTP 状态码、请求体、响应体；不暴露 Cookie / CSRF / 真实密码。

#### P3 ApiFox 最小证据（6–8 张）

目录：

```text
C-评论读取 (2)
C-评论写入 (4)
C-评论删除 (3)
C-评论治理 (3)
C-通知验证 (1)
```

| 截图 | 场景 |
|---|---|
| `p3-api-comment-create-200.png` | 一级评论成功 |
| `p3-api-comment-reply-200.png` | 回复成功 |
| `p3-api-comment-list.png` | 列表含回复 |
| `p3-api-comment-400.png` | 敏感词 / 空内容 / 超长任一 |
| `p3-api-comment-403.png` | 无权限删除 |
| `p3-api-comment-404.png` | 不存在文章 / 评论 |
| `p3-api-admin-hide.png` | 隐藏 / 恢复 + 计数 |
| `p3-db-notification-comment.png` | DB 确认 COMMENT / REPLY |

执行结果：8/8 截图完成；C1=16，R1=18；创建、回复、列表、400、403、404、隐藏/恢复、DB 通知均通过。

#### P4 ApiFox 最小证据（8 张）

| 截图 | 场景 |
|---|---|
| `p4-api-follow-200.png` | 关注成功 |
| `p4-api-follow-idempotent.png` | 重复关注，粉丝数不变 |
| `p4-api-follow-self-400.png` | 关注自己 400 |
| `p4-api-following-feed.png` | 关注流只出已关注作者 |
| `p4-api-unfollow.png` | 取关后计数/关注流变化 |
| `p4-api-profile.png` | 作者主页 followed / 粉丝数 |
| `p4-api-feedback.png` | 减少推荐后信息流过滤 |
| `p4-db-notification-follow.png` | DB 确认 FOLLOW 通知 |

执行结果：8/8 截图完成；F0=0，关注、重复关注、关注自己 400、关注流、取关、作者主页、减少推荐、FOLLOW 通知均通过。

#### Issue #2 验收截图（4 张，2026-11-29）

| 截图 | 场景 | 结果 |
|---|---|---|
| `p6-page-favorite-remove-390.png` | 390px 我的收藏页 | 「取消收藏」白字 12px；无分类显示「未分类」 |
| `p6-page-followed-author-1440.png` | reviewer 已关注 creator 后看文章详情 | 显示「已关注」 |
| `p6-api-detail-followed-author.png` | `GET /api/v1/articles/1` | `code=200`，`authorId=2`，`followedAuthor=true` |
| `p6-page-self-no-follow-1440.png` | creator 看自己的文章 | 右侧无关注按钮 |

#### P5 前端走查（不单独截图）

按成员 C 决定，P5 页面不再单独截图；前端以实际浏览器走查确认（2026-11-28）：

| 走查项 | 结果 |
|---|---|
| 详情页 / 发现弹层：点赞、收藏、关注、评论、减少推荐 | 正常 |
| 作者主页：作品 / 粉丝 / 关注 Tab，粉丝/关注列表可点进用户主页 | 正常 |
| 我的收藏、关注流、评论治理页面 | 正常 |
| `/me` 三个统计数字：粉丝、关注、未读通知均可点击进入 | 正常 |
| 通知列表：列表展示、单条已读、全部已读 | 正常 |

ApiFox 证据仍保留 P2–P4，不重复截图。

### 7.5 P1 数据库验证

| 检查 | 结果 |
|---|---|
| 脚本执行 | `source sql/03_social.sql` 连续执行 2 次，均成功 |
| 表 | 5 张全部存在，均为 InnoDB / `utf8mb4_general_ci` |
| 外键 | 10 个 FK，均为 `ON DELETE RESTRICT` |
| 索引 | 4 个唯一键 + 7 个普通索引（见 3.3） |
| 全量回归 | P1 未改 Java；`mvn -B clean test` 仍 79 用例全绿 |

关键查询 `EXPLAIN`：

| 查询 | 命中索引 | Extra |
|---|---|---|
| 一级评论分页 | `idx_comment_article` | `Using where; Backward index scan` |
| 批量查回复 | `idx_comment_parent` | `Using index condition; Using where; Using filesort` |
| 粉丝列表 | `idx_followee` | `Using filesort`（按 `create_time` 排序，M1 数据量小可接受） |
| 我的收藏 | `idx_favorite_user_time` | `Backward index scan` |
| 点赞存在性 | `uk_like` | 空表 EXPLAIN 为 const / no matching row；唯一键已存在 |

> 回复与粉丝列表的 `filesort` 来自 `ORDER BY create_time` + `IN` / 单列索引；M1 数据量小可接受，P4 如需要再补时间索引。

### 7.6 图片与截图规范

- 成员 C 的所有设计图、页面截图、SQL 截图、测试截图统一放 `docs/screenshots/c/`。
- 命名：`pX-<类型>-<场景>.png`；类型用 `arch` / `er` / `flow` / `sql` / `api` / `page` / `test`，全小写、短横线、无中文和空格。
- P1 已有：`p1-arch-module.png`、`p1-er-social.png`、`p1-flow-like.png`、`p1-flow-comment.png`、`p1-flow-follow.png`、`p1-flow-feed-feedback.png`、`p1-sql-tables.png`。
- P1 的 SQL 只保留 `p1-sql-tables.png` 一张作为建表完成证据；表结构、索引、外键、EXPLAIN 已在 7.5 以文字记录，不再要求 13 张 SQL 截图。
- P2 起 ApiFox 示例：`p2-api-like-200.png`、`p2-api-like-idempotent.png`；P5 页面按成员 C 决定不单独截图，改为走查记录。
- P3 起每阶段默认只截 6–8 张核心证据，不逐接口截图；P2 的 13 张属于首次完整验证，后续不重复。

## 8. 联调与契约

### 8.1 P0 契约决策

| # | 契约 | 推荐方案（P0 采用） | 状态 |
|---|---|---|---|
| 1 | 关注流查询 | B 的 `ArticleQueryService` 增加 `feedByAuthors(authorIds, page, size, sort)`；C 先查关注 id | 待 P3 落地验证 |
| 2 | 我的收藏文章卡片 | B 增加 `cardsByIds(articleIds)`；C 按收藏时间排序 | P2 已接入 |
| 3 | 减少推荐过滤 | B 的 `feed` 增加 `currentUserId`，用 `NOT EXISTS reader_feedback` 排除 | 待 P3/P4 落地验证 |
| 4 | 详情互动状态 | B 的 `ArticleService.detail` 调 C 的 `InteractionQueryService.fillState(vo, viewerId)`；B 增加 `authorIdOf(articleId)` | P2/P3 已接入 |
| 5 | `/api/v1/users/**` 匿名访问 | 按接口文档“公开”，A 放行 GET；写接口仍 401 | 待 A 确认落地 |
| 6 | 粉丝 / 关注列表用户信息 | C 自有只读 XML join `sys_user`，A review | P5 已补 `username`，待 A review |

- 协作意向：A/B 表示可以配合（2026-11-27 成员 C 确认）。
- 共享页面钩子：B 的详情页 / 发现页 / 公共外壳由 B 合并 C 的按钮 id、脚本引入、侧栏入口。
- 共享文件：`SpringMvcConfig`、`ArticleQueryService`、`ArticleService`、`b-scripts.jspf`、`b-topbar.jspf`、`b-sidebar.jspf`、`接口文档.md`、`README.md`、`04_seed*.sql` 由 owner 合并，C 提 PR 或请 owner 代改。

### 8.2 联调记录

| 日期 | 对方 | 接口 / 事项 | 结果 |
|---|---|---|---|
| 2026-11-27 | A/B | 6 个契约方向确认 | 可以配合，具体落地在 P2–P4 验证 |
| 2026-11-28 | B | `cardsByIds` 与 `ArticleService.detail` 回填 `liked/favorited` | 已接入，待 ApiFox 验证 |
| 2026-11-28 | A | `GET /api/v1/notifications` | 404，A 未实现；`notification` 表已确认 LIKE / FAVORITE |
| 2026-11-28 | B | `authorIdOf(articleId)` | P3 已接入，删除评论时校验文章作者 |
| 2026-11-28 | B | `feedByAuthors(authorIds,page,size,sort)` | P4 已接入，关注流 |
| 2026-11-28 | B | `ArticleQuery.excludeFeedbackUserId` + `NOT EXISTS reader_feedback` | P4 已接入，减少推荐过滤 |
| 2026-11-28 | A | `/api/v1/users/**` 公开 | P4 已放行；写接口仍显式 401 |
| 2026-11-28 | B | 详情/发现/外壳页面 hook | P5 已接入；评论、互动、关注、减少推荐、导航入口 |
| 2026-11-28 | A | 账号中心通知数字可点击 | C 补 `/notifications` 页面与读取接口；`me.jsp` 仅改三个统计链接，请 A review；单独 commit |
| 2026-11-28 | C | 粉丝 / 关注直达 | `/users/{id}?tab=followers|following` 自动加载，用户行显示头像 + 昵称 + `@username · ID` |

## 9. AI 使用记录

全阶段统一记录在 [成员C-AI记录.md](../其他/成员C-AI记录.md)。本文件只保留结论；prompt、AI 建议、人工修改、验证方式写在该记录文件。

| 阶段 | 主要用途 | 结论 |
|---|---|---|
| P0 | 需求边界、契约设计、基线记录 | 需求与 6 个契约完成；评分对照表按决定移除 |
| P2 | 点赞 / 收藏、计数、通知、B 侧接入 | 代码与 95 用例完成；ApiFox 11/12 通过 |
| P3 | 评论、回复、治理、敏感词、日志 | 代码与 119 用例完成；ApiFox 8/8 通过 |
| P4 | 关注、粉丝、作者主页、关注流、减少推荐 | 代码与 132 用例完成；ApiFox 8/8 通过 |
| P5 | 详情互动、关注流、作者主页、我的收藏、评论治理页面 | 页面完成；走查后补粉丝/关注直达与通知读取（A 代改）；Issue #2 修复后 143 用例全绿 |
| P5 修正 | 粉丝/关注直达、用户行信息、账号中心统计链接 | 作者主页 Tab、`username`、`me.jsp` 最小补丁 |
| P5 代改 | 通知读取接口与 `/notifications` 页面 | 单独提交，提交说明“C 代改，A review” |

## 10. 增量记录

| 日期 | 增量 | 表 / 接口 / 页面 | 测试 | Commit |
|---|---|---|---|---|
| 2026-11-27 | P0：需求用例、契约确认、文档骨架 | 无代码 / SQL；仅文档 | 基线 79 用例全绿 | `7941a49`（pom 单独提交 `0320869`） |
| 2026-11-28 | P1：社交库表与设计图 | 5 张表；ER + 分层 + 4 张流程图 | 脚本执行 2 次 + EXPLAIN + 79 用例回归 | `1aecdab` |
| 2026-11-28 | P2：点赞 / 收藏闭环 | `PUT/DELETE like`、`favorite`、`GET /me/favorites`；详情状态回填 | 95 用例全绿；ApiFox 11/12 通过，通知 API 待 A | `4c14271` |
| 2026-11-28 | P3：评论 / 回复 / 治理 | `GET/POST /articles/{id}/comments`、`DELETE /comments/{id}`、`/admin/comments` | 119 用例全绿；ApiFox 8/8 通过 | `4aa3eca` |
| 2026-11-28 | P4：关注 / 粉丝 / 关注流 / 减少推荐 | `users/{id}/follow`、`followers`、`following`、`users/{id}`、`articles/following`、`feedback` | 132 用例全绿；ApiFox 8/8 通过 | `e41d492` |
| 2026-11-28 | P5：页面与联调 | 4 个页面、详情/弹层互动、social.css、4 个 JS；B 侧页面 hook | 141 用例全绿；前端走查通过（不单独截图） | `a4250f2` |
| 2026-11-28 | P5 修正：列表直达 | 作者主页 `tab` 参数、`UserSummaryVO.username`、`me.jsp` 三个统计链接 | 141 用例全绿 | 随 P5 提交 `a4250f2`；`me.jsp` 请 A review |
| 2026-11-28 | A 通知读取（C 代改） | 通知 API 4 个、`NotificationVO`、Mapper XML、`/notifications` 页面、`notifications.js`、侧栏入口 | 141 用例全绿；`NotificationServiceTest` 9 用例 | `1d6ca2f`（C 代改，A review） |
| 2026-11-29 | Issue #2 评审修复 | `s-card.jspf` 编码、`social.css` 选择器优先级、详情 `followedAuthor` 回填、自己文章隐藏关注按钮；另修 SQL 说明与 `following.jsp` 无用脚本 | 143 用例全绿 | 待提交 |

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
- 我的收藏 `total` 统计的是收藏关系，包含已下架 / 删除文章，页面卡片数可能少于总数；P6 如需可改为只统计已发布。

### 11.3 5 分钟演示步骤（计划）

1. 登录 `reader`，对已发布文章点赞、取消，重复点击展示计数不变。
2. 收藏 → 我的收藏 → 取消收藏。
3. 评论、回复、敏感词 400；分别用评论作者 / 文章作者 / 审核者删除。
4. 关注作者、取关；查看作者主页、粉丝列表；打开关注流。
5. 对一条内容“减少推荐”，刷新发现页确认消失，再恢复。
6. 打开通知列表，确认点赞 / 收藏 / 评论 / 回复 / 关注各一条。

## 12. 附录

- 分支：`feat/c-login`（已推送到 `origin/feat/c-login`）；基线 commit：`bbfbafa`；P0 文档提交 `7941a49`，pom 提交 `0320869`；P1 提交 `1aecdab`；P2 提交 `4c14271`；P3 提交 `4aa3eca`；P4 提交 `e41d492`；P5 提交 `a4250f2`；A 通知代改 `1d6ca2f`。
- 环境：Apache Maven 3.9.6；JDK 17.0.18；MySQL 9.3.0；Tomcat 9 + cargo，`http://127.0.0.1:18080/qingxiang/`。
- 数据库：`qingxiang` 现有 4 个用户、8 篇文章；已发布文章 id `4/3/2`，可用于互动测试。
- 演示账号：`reviewer / creator / reader`，密码均为 `123456`。
- `pom.xml` 本地改动：`lombok.version` 1.18.34 → 1.18.48，另增加 1 行空行（共 2 插入 1 删除）；不属于 C 业务代码，提交时单独说明。
- SQL：`sql/03_social.sql`（P1 已创建并执行；P1 证据见 7.5）。
- README：SQL 执行顺序已加入 `03_social.sql`，合并前请 A review。
- 接口文档：`docs/分工/接口文档.md` 第 10–13 章。
- 截图：`docs/screenshots/c/`（P1 设计图与 SQL 表清单；P2 起 ApiFox 与页面截图）。
- AI 记录：`docs/其他/成员C-AI记录.md`。
