# 成员 C · AI 交互与过程记录

> 全阶段只保留这一份。原则：记录“为什么这样做、我让 AI 做了什么、AI 给了什么、我改了什么、怎么验证”，不写“AI 生成了代码”。
> 评分对照自查表不属于开发文档，也不放在这里；答案辩前按评分表临时整理一页即可。

## 1. 我和 AI 的分工

- **我负责**：确定模块边界和文档取舍、确认契约、确认数据库执行方式、提供截图、执行 git 提交、最终验收。
- **AI 负责**：阅读代码与文档、给方案、按确认方案生成文档/代码草案、执行可验证命令、整理阶段记录。
- **使用方式**：先让 AI 读现状并给方案 → 我拍板 → AI 按确认方案动手 → 我验证并提交。
- **git 提交始终由我做**，AI 只负责改文件。

## 2. 阶段总览

| 阶段 | 主题 | 状态 | Commit |
|---|---|---|---|
| P0 | 需求边界、契约、基线、文档骨架 | 已完成 | 文档 `7941a49`，pom `0320869` |
| P1 | 5 张社交表、E-R 图、流程图 | 已完成 | `1aecdab` |
| P2 | 点赞 / 收藏闭环 | 已完成（通知 API 待 A） | `4c14271` |
| P3 | 评论 / 回复 / 评论治理 | 已完成 | `4aa3eca` |
| P4 | 关注 / 粉丝 / 关注流 / 减少推荐 | 已完成 | `e41d492` |
| P5 | 页面与联调 | 代码完成，待三档截图 | — |
| P6 | 全量测试、ApiFox、答辩材料 | 待开始 | — |

---

## 3. P0：需求边界、契约与基线

### 3.1 我让 AI 做什么

- 阅读现有项目和六份文档，告诉我成员 C 到底要做什么。
- 按评分表给一个分阶段方案，说明每阶段我做什么、AI 做什么、怎么验收。
- 建立开发文档和过程记录骨架。

### 3.2 AI 给了什么

- 项目现状：A/B 已完成，C 的点赞/收藏/评论/关注/反馈完全没有代码。
- 关键缺口：详情 VO 的 `liked/favorited/followedAuthor` 没人回填；`/articles/following` 需要登录校验；`/api/v1/users/**` 当前未放行。
- P0–P6 分阶段方案和 6 个跨模块契约建议。
- 开发文档骨架、AI 记录骨架。

### 3.3 我改了什么、决定了什么

- 分支沿用 `feat/c-login`，不另建分支。
- `pom.xml` 的 lombok 改动保留，单独提交 `0320869`，并在文档记录。
- 6 个契约按 AI 推荐方案执行，A/B 表示可以配合。
- 文档只保留两份：`docs/开发文档/开发文档-成员C.md` 和本文件；测试报告、演示脚本并入开发文档，不单独建。
- **评分对照大表不要**：开发文档只写模块本身；AI 记录只写过程。

### 3.4 遇到的问题与解决

| 问题 | 我怎么让 AI 解决 |
|---|---|
| AI 记录最初放在 `docs/ai/`，我在代码视图里没看到 | 让 AI 移到 `docs/其他/成员C-AI记录.md`，并删除空目录 |
| 初始方案要建测试报告、演示脚本等多份文档 | 让 AI 合并进开发文档，只保留两份 |
| `pom.xml` 有本地改动，可能混进 C 的提交 | 让 AI 单独记录改动内容；我单独提交 |
| 测试启动报 `log4j ... \logs\qingxiang.log` | 确认只是告警，不影响测试；记录为已知问题 |

### 3.5 怎么验证

- `mvn -B clean test`：14 个测试类、79 个用例，失败 0，BUILD SUCCESS。
- 数据库：4 个用户、8 篇文章；已发布文章 id `4/3/2`，可用于互动测试。
- 三个演示账号 `reviewer / creator / reader` 均可登录。
- 我提交 P0：文档 `7941a49`，pom `0320869`。

---

## 4. P1：社交库表与设计图

### 4.1 我让 AI 做什么

- 按推荐方案生成 5 张社交表。
- SQL 由 AI 执行，不要演示种子数据。
- 同意两处索引优化：评论索引加 `deleted`；收藏加 `user_id + create_time`。
- README 的 SQL 顺序由 AI 改，并注明请 A review。
- 设计图由我导出 PNG，AI 负责重命名并插回开发文档。

### 4.2 AI 给了什么

- `sql/03_social.sql`：`article_like`、`article_favorite`、`comment`、`user_follow`、`reader_feedback`。
- 10 个外键、4 个唯一键、8 个普通索引；脚本可重复执行。
- 开发文档第 3 章字段/索引/外键、模块分层图、社交 E-R 图、4 张流程图。
- 7.5 的 `EXPLAIN` 验证结果。
- README 的 SQL 顺序更新。

### 4.3 我改了什么、决定了什么

- **不加种子数据**：点赞/评论/关注在 P2–P4 实测时自然产生。
- **不要 13 张 SQL 截图**：只保留 `p1-sql-tables.png` 一张；表结构、索引、外键、EXPLAIN 用文字记录。
- **图片统一放 `docs/screenshots/c/`**：以后 C 的所有设计图、页面截图、测试截图都放这里。
- **开发文档去评分表**：评分表不是开发文档内容，后续也不放回来。
- 我导出 6 张设计图，AI 重命名为 `p1-arch-module.png`、`p1-er-social.png`、`p1-flow-like/comment/follow/feed-feedback.png`，并插入 3.5 和 5.2。

### 4.4 遇到的问题与解决

| 问题 | 我怎么让 AI 解决 |
|---|---|
| `cmd /c` 执行建表脚本被环境拦截 | 改成 `mysql -e "source ..."` 执行 |
| `SHOW CREATE TABLE` 报 `No database selected` | 命令前加 `USE qingxiang;` |
| 文档里是 Mermaid 源码，我看不到图 | 我导出 PNG；AI 重命名并插入文档，不再依赖 Mermaid 渲染 |
| SQL 截图清单 13 张太多 | 让 AI 删掉长清单和命令，只留 1 张表清单 |
| 开发文档内容堆砌、评分表占篇幅 | 让 AI 删掉评分表，把文档收回到模块本身 |
| 重命名截图后 Git 显示 `AD p1-01-tables.png` | 提交前执行 `git add -A docs/screenshots/c` 清理 |
| 回复/粉丝列表 `EXPLAIN` 有 `filesort` | M1 数据量小，记录为可接受，P4 如需要再补索引 |

### 4.5 怎么验证

- 建表脚本连续执行 2 次，均成功。
- 5 张表均为 InnoDB / `utf8mb4_general_ci`；10 个外键全部 `ON DELETE RESTRICT`。
- `EXPLAIN`：
  - 一级评论命中 `idx_comment_article`；
  - 回复命中 `idx_comment_parent`；
  - 粉丝列表命中 `idx_followee`；
  - 我的收藏命中 `idx_favorite_user_time`。
- `mvn -B clean test` 仍 79 用例全绿。
- 6 张设计图已插入开发文档 3.5 / 5.2；`p1-sql-tables.png` 作为 SQL 证据。
- 我提交 P1：`1aecdab`（11 个文件，含 SQL、开发文档、AI 记录、README、7 张截图）。

---

## 5. P2：点赞 / 收藏

### 5.1 我让 AI 做什么

- 实现 `PUT/DELETE /articles/{id}/like`、`favorite`，以及 `GET /me/favorites`。
- 唯一键幂等：重复点赞 / 收藏不重复计数，取消不为负。
- 点赞 / 收藏成功后通知作者，自己操作自己不发。
- 详情返回 `liked/favorited` 正确。
- 补 P2 单元 / 集成测试。
- 给出 ApiFox 项目名、目录名、接口名和截图命名，我负责跑 ApiFox。

### 5.2 AI 给了什么

- `ArticleLike`、`ArticleFavorite` 实体和 Mapper / XML。
- `ArticleCountService`：`like_count` / `favorite_count` 原子 +1、`GREATEST(-1, 0)`。
- `InteractionService`：点赞 / 收藏 / 取消 / 我的收藏 / 通知。
- `InteractionApiController`：5 个接口。
- `InteractionQueryService`：给详情回填 `liked/favorited`。
- B 侧最小接入：`ArticleQueryService.cardsByIds`、`ArticleService.cardsByIds`、`ArticleService.detail` 调 C 回填。
- 测试：`InteractionServiceTest` 10、`InteractionQueryServiceTest` 2、`ArticleLikeMapperIntegrationTest` 2、`ArticleCountServiceTest` 2。

### 5.3 我改了什么、决定了什么

- 按建议让 AI 直接改 B 的最小代码：`cardsByIds` + 详情回填；我 review 后提交。
- 我的收藏放 P2，用 B 的 `cardsByIds` 组装卡片，保持收藏时间倒序。
- ApiFox 由我跑、我截图；AI 只给结构和命名。
- 截图统一 `docs/screenshots/c/`，P2 用 `p2-api-*.png`。

### 5.4 遇到的问题与解决

| 问题 | 我怎么让 AI 解决 |
|---|---|
| 本地 18080 没启动，cargo 配置的 Tomcat 路径不存在 | 不做真实 HTTP 冒烟，先用单元 / 集成测试验证；ApiFox 由我在能启动的环境跑 |
| 本地 IDEA 实际地址是 `localhost:8080/qingxiang_war_exploded`，不是 README 的 18080 | 用 PowerShell 调登录接口返回 200 + 64 位 csrfToken，ApiFox 环境按实际地址配置 |
| `ArticleService` 新增 `InteractionQueryService` 依赖后，原有测试构造器不匹配 | AI 更新 `ArticleServiceTest`，注入 mock，原有 11 个用例继续通过 |
| 计数逻辑要防负数、防重复 | 用唯一键 + `INSERT IGNORE` 影响行数；计数 SQL 用 `GREATEST(x-1, 0)` |
| 详情 `liked/favorited` 原本恒 false | B 的 `ArticleService.detail` 调 C 的 `InteractionQueryService.fillState` |
| `GET /api/v1/notifications` 返回 404 | A 的通知列表 Controller 还没实现；C 不越权写 A 的接口。P2 改用 `notification` 表查询验证，P6 再和 A 联调 |

### 5.5 怎么验证

- `mvn -B clean test`：18 个测试类、95 个用例，失败 0、错误 0。
- `ArticleLikeMapperIntegrationTest` 证明 `INSERT IGNORE` 第一次 1、第二次 0。
- `ArticleCountServiceTest` 证明 +1 / -1 后回到原值。
- `InteractionServiceTest` 覆盖重复操作、取消、通知、自己操作不通知、404。
- ApiFox 实测：点赞、收藏、幂等、取消、我的收藏、详情状态、401、404 均通过，截图已保存。
- 通知列表 API 返回 404：A 的 Controller 未实现；C 侧 `NotificationService` 已写入，数据库已有 3 条 LIKE/FAVORITE 记录。

### 5.6 ApiFox 记录

项目：`轻享图文 API`；环境：`本地`，baseUrl `http://localhost:8080/qingxiang_war_exploded`（IDEA exploded；cargo 则是 `http://127.0.0.1:18080/qingxiang`）；根目录：`接口`。
登录后从 `data.csrfToken` 取 token，写接口加 `X-CSRF-Token`；Cookie 由 ApiFox 自动保存。

| 目录 | 数量 | 接口 |
|---|---|---|
| 公共前置 | 2 | `POST reader 登录`、`POST creator 登录` |
| C-点赞收藏 | 8 | 点赞成功 / 重复点赞 / 取消 / 重复取消；收藏成功 / 重复收藏 / 取消 / 重复取消 |
| C-权限与异常 | 4 | 未登录点赞 401、未登录收藏 401、不存在文章点赞 404、不存在文章收藏 404 |
| C-我的收藏 | 2 | 我的收藏、取消后收藏列表 |
| C-详情互动 | 2 | 点赞后详情、收藏后详情 |
| C-通知验证 | 1 | creator 通知列表 |

| 用例 | 接口 | 账号 | 预期 | 截图 | 结果 |
|---|---|---|---|---|---|
| P2-API-01 | `PUT /articles/4/like` | reader | 200，`liked=true`，计数 +1 | `p2-api-like-200.png` | PASS |
| P2-API-02 | 再次 `PUT /articles/4/like` | reader | 200，计数不变 | `p2-api-like-idempotent.png` | PASS |
| P2-API-03 | 连续两次 `DELETE /articles/4/like` | reader | 200，`liked=false`，计数回退且不为负 | `p2-api-like-cancel-idempotent.png` | PASS |
| P2-API-04 | `PUT /articles/4/favorite` | reader | 200，`favorited=true`，计数 +1 | `p2-api-favorite-200.png` | PASS |
| P2-API-05 | 再次 `PUT /articles/4/favorite` | reader | 200，计数不变 | `p2-api-favorite-idempotent.png` | PASS |
| P2-API-06 | 连续两次 `DELETE /articles/4/favorite` | reader | 200，`favorited=false`，计数回退 | `p2-api-favorite-cancel-idempotent.png` | PASS |
| P2-API-07 | 未登录点赞 / 收藏 | 匿名 | 401 | `p2-api-401.png` | PASS |
| P2-API-08 | 点赞 / 收藏不存在文章 | reader | 404 | `p2-api-404.png` | PASS |
| P2-API-09 | `GET /me/favorites` | reader | 200，返回收藏卡片 | `p2-api-favorites.png` | PASS |
| P2-API-10 | 取消收藏后 `GET /me/favorites` | reader | 列表不再出现该文章 | `p2-api-favorites-after-cancel.png` | PASS |
| P2-API-11 | 点赞后 `GET /articles/4` | reader | `liked=true` | `p2-api-detail-liked.png` | PASS |
| P2-API-12 | `GET /notifications` | creator | 出现 LIKE / FAVORITE 通知 | `p2-db-notification.png` | BLOCKED：A 接口 404；DB 已验证 |

> 通知表实测：`receiver_id=2`（creator）、`actor_id=3`（reader）、`target_id=4`，已有 `LIKE` / `FAVORITE` 记录。

### 5.7 下一步

- 通知列表 API 是 A 的待办；P6 联调时再跑 `/api/v1/notifications`。
- P2 其余用例已通过，截图已保存；已提交 `4c14271`。
- 已创建项目级薄 skill：`.trae/skills/qx-c-phase-delivery/SKILL.md`；P3 起 ApiFox 默认只截 6–8 张核心证据。

## 6. P3：评论 / 回复 / 治理

### 6.1 我让 AI 做什么

- 实现评论列表、发表评论、回复、删除、后台治理。
- 一级评论 + 一层回复；敏感词拦截；三种删除权限。
- `comment_count` 原子更新，删除/隐藏/恢复同步。
- 通知：评论通知文章作者，回复通知被回复人，自己不通知。
- 审核者删除/隐藏/恢复写操作日志。
- 补测试，按 6–8 张截图策略跑 ApiFox。

### 6.2 我确认的决策

- 删除一级评论时，连带删除它下面的回复。
- 删除权限：评论作者 / 文章作者 / 审核者（`comment:manage`）。
- B 增加 `authorIdOf(articleId)`，由 AI 直接改最小代码。
- 隐藏/恢复一级评论时，也连带处理回复，保证 `comment_count` 一致。

### 6.3 AI 给了什么

- `Comment` 实体、`CommentMapper` + XML。
- `CommentService`：列表、发表、回复、删除、隐藏/恢复。
- `SensitiveWordFilter`：本地敏感词表。
- `CommentApiController`：5 个接口。
- `CommentCreateRequest`、`CommentStatusRequest`、`CommentVO`、`AdminCommentVO`。
- B 侧 `authorIdOf`，`ArticleCountService` 评论计数 +1/-1/按数量增减。
- 测试：`CommentServiceTest` 16、`SensitiveWordFilterTest` 4、`CommentMapperIntegrationTest` 3、`ArticleCountServiceTest` 增加 1。

### 6.4 遇到的问题与解决

| 问题 | 怎么解决 |
|---|---|
| P2 的 `ArticleLikeMapperIntegrationTest` 失败，因为数据库里有之前 API 测试留下的点赞 | 测试开始先 `deleteByUserAndArticle` 清理，再验证幂等；不依赖环境残留 |
| 删除一级评论后回复变孤儿、计数不一致 | 一级评论删除/隐藏/恢复都连带处理回复，按可见数量回退/回加 |
| 评论列表每条查回复会 N+1 | 一级评论分页后，`parent_id IN (...)` 批量查回复 |
| 文章作者删评论需要作者 id | B 的 `ArticleQueryService` 增加 `authorIdOf` |

### 6.5 怎么验证

- `mvn -B clean test`：21 个测试类、119 个用例，失败 0、错误 0。
- `CommentMapperIntegrationTest` 验证一级分页 + 批量回复、治理筛选、连带删除。
- `CommentServiceTest` 覆盖字数、敏感词、层级、三种删除权限、计数、通知、治理。
- ApiFox 8 张证据已完成：
  - C1 = 16（reader 的一级评论）
  - R1 = 18（p3tester 对 16 的回复）
  - 创建、回复、列表、400、403、404、隐藏/恢复、DB 通知均通过。
- A 的通知读取 API 仍是 404，通知用 `notification` 表验证 COMMENT / REPLY。

### 6.6 P3 ApiFox 最小证据（6–8 张）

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

### 6.7 下一步

- P3 已提交 `4aa3eca`。
- 进入 P4：关注、粉丝、作者主页、关注流、减少推荐。

## 7. P4：关注 / 分发

### 7.1 我让 AI 做什么

- 关注 / 取关、粉丝与关注列表、作者主页、作者文章、关注流。
- 减少推荐 / 恢复推荐，只影响当前账号。
- 关注计数原子更新，被关注者收到 FOLLOW 通知，自己关注自己不通知。
- 关注流只出已关注作者的已发布文章。
- B 增加 `feedByAuthors`、`excludeFeedbackUserId`；A 放行 `/api/v1/users/**`。

### 7.2 确认的决策

- 关注流：B 提供 `feedByAuthors(authorIds,page,size,sort)`，C 先查关注 id。
- 减少推荐：B 的 `ArticleQuery` 增加 `excludeFeedbackUserId`，SQL 用 `NOT EXISTS reader_feedback`。
- 用户信息：C 自有只读 SQL join `sys_user`；关注目标校验用 A 的 `UserService`。
- `/api/v1/users/**` 公开，A 加入登录拦截器放行；写接口仍显式 401。

### 7.3 AI 给了什么

- `UserFollow`、`ReaderFeedback` 实体。
- `UserFollowMapper`、`ReaderFeedbackMapper` + XML。
- `FollowService`、`FeedbackService`。
- `FollowApiController`、`FeedbackApiController`。
- `UserSummaryVO`、`UserProfileVO`、`FollowStateVO`、`FeedbackRequest`。
- B 侧 `feedByAuthors`、`ArticleQuery` 两个字段、`selectFeed` 过滤。
- A 侧拦截器放行 `/api/v1/users/**`。
- 测试：`FollowServiceTest` 8、`FeedbackServiceTest` 3、`UserFollowMapperIntegrationTest` 2。

### 7.4 遇到的问题与解决

| 问题 | 怎么解决 |
|---|---|
| 粉丝列表 `followed` 测试预期写错：`followed` 表示“访问者是否关注列表里的人”，不是“列表里的人是否关注访问者” | 修正测试断言；关注列表再验证 `followed=true` |
| 关注流需要跨 `article` 表查询 | B 增加 `feedByAuthors`，C 只传关注 id |
| 减少推荐需要影响发现流 | B 的 `selectFeed` 加 `NOT EXISTS reader_feedback`，发现流入口放当前用户 id |
| `users/**` 原来被登录拦截器拦住 | A 放行该前缀；C 写接口仍显式 401 |

### 7.5 怎么验证

- `mvn -B clean test`：24 个测试类、132 个用例，失败 0、错误 0。
- 关注自己 400、重复关注计数不变、取关计数回退、关注流空/非空、作者主页文章数、减少推荐已发布校验。
- ApiFox 8/8 完成：F0=0；关注、重复关注、关注自己 400、关注流、取关、作者主页、减少推荐、FOLLOW 通知 DB 均通过。

### 7.6 P4 ApiFox 最小证据（8 张）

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

### 7.7 下一步

- P4 已提交 `e41d492`。
- 进入 P5：详情互动区、作者主页、关注流、我的收藏、评论治理页面。

## 8. P5：页面与联调

### 8.1 我让 AI 做什么

- 新增关注流、作者主页、我的收藏、评论治理四个页面。
- 详情页 / 发现弹层接入点赞、收藏、关注、评论、减少推荐。
- 复用现有外壳、卡片、设计令牌；新增 `social.css`。
- 公共导航加入关注、收藏入口；只做 B 页面最小 hook。

### 8.2 AI 给了什么

- 页面控制器：`FollowingPageController`、`UserProfilePageController`、`FavoritesPageController`、`AdminCommentPageController`。
- JSP：`following.jsp`、`user-profile.jsp`、`favorites.jsp`、`admin-comments.jsp`、`common/s-card.jspf`。
- 样式：`static/css/social.css`。
- 脚本：`interaction.js`、`follow.js`、`favorites.js`、`social-admin.js`。
- B hook：`article-detail.jsp`、`discover.jsp`、`feed.js`、`b-topbar.jspf`、`b-sidebar.jspf`、`b-mobile-nav.jspf`。

### 8.3 关键实现

- 详情页与弹层共用 `interaction.js`；弹层由 `feed.js` 填充后派发 `qx:detail`。
- 评论列表、回复、删除、计数刷新在同一套逻辑里。
- 作者主页作品/粉丝/关注 Tab；粉丝/关注列表懒加载。
- 收藏页取消收藏后移除卡片；评论治理页筛选、隐藏、恢复、删除。
- 三档响应式：1440 / 768 / 390。

### 8.4 怎么验证

- `mvn -B clean test`：25 个测试类、143 个用例全绿（新增 `NotificationServiceTest` 9 个）。
- 成员 C 已在浏览器实际走查前端页面，确认无问题；P5 不再单独截图。

### 8.5 P5 前端走查（替代截图）

| 走查项 | 结果 |
|---|---|
| 详情页 / 发现弹层互动 | 正常 |
| 作者主页作品 / 粉丝 / 关注 Tab | 正常 |
| 粉丝/关注列表：头像、`@username · ID`、点击进主页 | 正常 |
| 我的收藏、关注流、评论治理 | 正常 |
| `/me` 三个统计数字可点击 | 正常 |
| 通知列表、单条已读、全部已读 | 正常 |

### 8.6 下一步

- P5 与通知代改已提交并推送到 `feat/c-login`：`a4250f2`、`1d6ca2f`。
- 进入 P6：全量回归、ApiFox 通知接口证据、A review、合并 `main`、答辩材料。

### 8.7 P5 走查修正与通知代改

**我提出的问题**

- `/me` 三个统计数字只是静态展示：粉丝、关注、未读通知点进去都没有内容。

**确认的决策**

- 粉丝 / 关注复用作者主页 Tab，不新增重复页面；作者主页支持 `?tab=followers|following` 直达。
- 列表每行显示头像、昵称、`@username · ID`，整行可点进 `/users/{id}`。
- `me.jsp` 属于 A，C 只把三个 `.stat` 改成链接，提交说明请 A review。
- 通知读取归 A；A 不方便时 C 代改，但必须单独 commit，说明“C 代改，A review”。

**AI 给了什么**

- 作者主页 `tab` 参数与 `follow.js` 初始化；`UserSummaryVO` / XML 增加 `username`。
- 通知读取：`NotificationVO`、Mapper XML、Service 列表/未读数/已读、4 个 API、`/notifications` 页面与 `notifications.js`。
- 通知跳转：文章 → 文章页；评论 / 回复 → 所属文章；关注 → 触发人主页。
- `NotificationServiceTest` 9 个用例覆盖跳转、类型筛选、未读、已读 404 边界。

**怎么验证**

- `mvn -B clean test`：25 个测试类、143 个用例全绿。
- 用户重启后走查：`/me` 三个数字均可点；粉丝/关注列表可见头像、`@username · ID`；未读通知页可看列表并全部已读。

**提交边界**

- P5 修正随 `feat(c)` 提交；`me.jsp` 在说明里请 A review。
- 通知读取单独提交：`feat(a): 补通知读取接口与未读页面（C 代改，A review）`。

## 9. P6：评审修复、测试与答辩

### 9.1 Issue #2 评审修复（2026-11-29）

- A 在 GitHub Issue #2 提出 4 个必修问题，C 逐条修复：
  - `s-card.jspf` 末尾补 `pageEncoding`，修复「取消收藏」「未分类」乱码。
  - `social.css` 给 `.s-card-remove`、`.s-card-more`、`.s-follow-btn`、`.s-danger` 加 `.qx-app` 前缀，恢复白字 / 12px 和红色关注按钮。
  - `InteractionQueryServiceImpl` 注入 `UserFollowMapper`，详情回填 `followedAuthor`；补「已关注」「自己看自己」用例。
  - 详情页用 `c:if`、发现弹层用 `data-user-id` 判断，自己文章不显示关注按钮。
- 顺手修：`sql/03_social.sql` 重跑说明、`following.jsp` 去掉无用的 `follow.js`、文档补收藏 `total` 说明。
- 验证：`mvn -B clean test` 25 个测试类、143 个用例全绿；按 issue 清单浏览器走查，4 张截图见开发文档 7.4。
- 未改：`b.css`、`pom.xml`（lombok 1.18.48 保留，本机 JDK17 需要）。

> 重点：全量测试、ApiFox 全量证据、5 分钟演示、遗留问题。
