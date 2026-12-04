# 轻享图文 M1 · 问题台账与解决记录（按 A / B / C 归类）

> 统计范围：从 `Initial commit`（`325a495`）到 `v1.0.1` 收尾（含 v1.0.0 之后的 6 条遗留修复）。
> 数据来源：Git 提交历史、GitHub Issue [#1](https://github.com/JFT-Group/QingXiangTuWen/issues/1) / [#2](https://github.com/JFT-Group/QingXiangTuWen/issues/2)、`docs/其他/issue-feat-b-article.md`、`docs/开发文档/开发文档-成员B.md`、合并前审计记录，v1.0.0 前的 15 个逐问题修复提交，以及 v1.0.1 的 6 条遗留修复。
> 状态图例：✅ 已解决　⚠️ 部分解决　⏳ 未关闭。

## 0. 总览

### 0.1 分工口径

| 模块 | 负责人 | 边界 | 主要文件 |
|---|---|---|---|
| A 账号、权限与治理 | 成员 A | 登录注册、BCrypt、RBAC、AOP 权限、用户/日志/通知、个人资料 | `sys_user/sys_role/sys_permission/operation_log/notification`、`Auth*`、`PermissionAspect`、`NavModelAdvice`、`me.jsp` |
| B 内容、分类与审核 | 成员 B | 文章 CRUD、状态机、分类树、审核/批量/下架、搜索、媒体与头像上传 | `article/category/article_review`、`Review*`、`Category*`、`admin-reviews.jsp`、`admin-categories.jsp` |
| C 互动、关注与分发 | 成员 C | 点赞、收藏、评论/回复、关注/粉丝、关注流、减少推荐 | `article_like/article_favorite/comment/user_follow/reader_feedback`、`s-card.jspf`、`social.css`、`follow.js` |

### 0.2 数量统计

| 模块 | 问题数 | ✅ 已解决 | ⚠️ 部分 | ⏳ 未关闭 |
|---|---:|---:|---:|---:|
| A 账号/权限/治理 | 14 | 14 | 0 | 0 |
| B 内容/分类/审核 | 24 | 24 | 0 | 0 |
| C 互动/关注/分发 | 6 | 6 | 0 | 0 |
| 跨模块 / 工程 | 5 | 5 | 0 | 0 |
| **合计** | **49** | **49** | **0** | **0** |

> 另有 2 条 M1 明确接受、不修的问题，单列在 §5。

---

## 1. 模块 A：账号、权限与治理

| 编号 | 问题与现象 | 根因 | 解决方式 | 提交 / 证据 | 状态 |
|---|---|---|---|---|---|
| A-01 | 匿名调用写接口返回 **403**，前端无法区分“没登录”和“没 CSRF” | 公开 GET 排除登录拦截后，匿名 POST 先撞 CSRF 拦截器 | 新增 `ApiWriteAuthInterceptor`（`/api/**`，GET/HEAD/OPTIONS 放行），注册在 CSRF 之前；匿名写 → 401，登录但缺 CSRF → 403 | `7fbc252` | ✅ |
| A-02 | 账号中心是独立页面，没有顶栏/左侧索引/移动导航，与其它页面导航不一致 | `/me` 早期按独立页实现 | `/me` 接入统一外壳（顶栏 + 侧栏 + 移动端导航，账号中心高亮、无返回按钮）；顶栏头像指向 `/me` | `1a28f9c`、`715b18c` | ✅ |
| A-03 | 修改昵称/简介/头像返回 **405**，头像上传后资料不更新 | 只做了页面展示，缺 `PUT /api/v1/me/profile`；前端仍调旧地址 | 新增资料接口（昵称/简介/头像），头像先 `POST /api/v1/files/avatar` 再更新 profile；`mine.js` 改调新接口 | `1a28f9c` | ✅ |
| A-04 | 账号页表单宽度与上方统计卡不齐、内容块偏左、头像更换按钮像个黑点 | 页面细节未按 UIUX 规范对齐 | 分别修正表单宽度、内容块居中、头像按钮改白底图标 | `acb75d0`、`9561332`、`bbfbafa` | ✅ |
| A-05 | 阅读者（READER）被授予 `article:create`，与“阅读者只读”的文档冲突 | 早期 `05` 种子权限过宽 | 收回 READER 创作权限，只给 CREATOR/REVIEWER；同时递增 `session_version` 让旧会话失效 | `3aa9155` + Issue #1 P1-3 | ✅ |
| A-06 | 通知中心只有列表，缺“单条已读/全部已读/未读数”接口与未读页面 | A 的通知模块切片未完成，阻塞 C 的关注/评论通知展示 | C 临时代补通知读取接口与未读页面（`1d6ca2f`，注明“C 代改，A review”），A 复核后合并 | `1d6ca2f` | ✅ |
| A-07 | 左侧索引入口没有“未读通知”提示，只有通知列表里每条有圆点 | 页面公共模型没有未读数 | 新增 `NavModelAdvice`（只作用于 page 包）注入 `navUnreadCount`；`b-sidebar.jspf` 在 `>0` 时渲染 `.side-dot` | `261cb3c` | ✅ |
| A-08 | 通知页点“全部已读”整页刷新，慢且丢滚动位置 | 处理完直接 `location.reload()` | 改为就地更新：清 `is-unread`、删每行圆点、摘要改“未读 0”、隐藏按钮、移除侧栏红点 | `f1a9c31` | ✅ |
| A-09 | 把头像/简介改成空值时保存无效，旧值仍保留 | MyBatis-Plus `updateById` 默认忽略 `null` 字段 | 可空字段改用 `LambdaUpdateWrapper.set(field, null)` 显式置空；`AuthService.updateProfile` 按此实现 | `1a28f9c` | ✅ |
| A-10 | 侧栏“分类管理”入口用 `article:review` 守门，而不是 `category:manage`；当前 REVIEWER 两个权限都有所以未暴露，换角色会点进去 403 | 导航权限码与接口权限码不一致 | 已改为 `category:manage` 单独守门；审核台仍用 `article:review` | `0fa3a4f` | ✅ |
| A-11 | 管理员改完自己的权限，下一脚就被弹「未登录」 | `PermissionAdminService.replace` 给目标账号 `session_version + 1`；目标正好是操作者自己，旧会话随即失效 | 原地换票：`SessionUtil.refreshLoginUser` 写入新权限与新版本，不轮换 sessionId、不动 CSRF；改别人仍照旧踢下线 | `b813f51` | ✅ |
| A-12 | 操作日志的时间列在用户机器上被吃掉秒数末位，开发机不复现 | 时间列宽写成 `calc(13em + 20px)`，`em` 取的是表头 12px，正文是 14px，宽度与内容不同基准，零余量 | 定长列一律写像素：时间 200、操作人 104、动作 96、对象 116、结果 72、IP 116；理由列 `calc(100% - 704px)`，`≤900px` 整表横滚 | `52acae5` | ✅ |
| A-13 | 日志页能选出「登录 + 评论」这类不存在的组合，筛完是一片空列表 | 动作与对象两个下拉各筛各的，没有互斥关系 | 选项带 `data-target`：选动作时对象只留唯一可能值并立即查询；先选对象则动作只留该对象的动作，冲突退回「全部」 | `c023618` | ✅ |
| A-14 | 编辑账号弹层里的用户名有光标闪烁，看着像能改 | 用了 `input disabled`，本质仍是输入框，hover 是 I 型光标 | 换成 `.field-static` 纯文本；顺带把账号列改定长全显示、昵称列改为格内滚动 | `c023618` | ✅ |

---

## 2. 模块 B：内容、分类与审核

### 2.1 Issue #1 中的 P0 / P1

| 编号 | 问题与现象 | 根因 | 解决方式 | 提交 / 证据 | 状态 |
|---|---|---|---|---|---|
| B-01 | `/api/v1/reviews/**`、`/api/v1/categories/**`、`/admin/reviews`、`/admin/categories` 全部 404；文章提交后永远停在 PENDING | 审核台与分类管理整块未实现 | 补齐 `ReviewService/ReviewActionService/ReviewBatchRunner`、`ReviewApiController`、`CategoryApiController`、`AdminArticleApiController`、`AdminPageController` 与两个 JSP；状态机条件更新，0 行 → 409 | `268e1dc` | ✅ |
| B-02 | `sql/02_content.sql` 中文句号导致建表 **1064** | SQL 文本笔误 | 句号改逗号（合并阻塞的最小代修，后续由 B 维护） | `1c52d5e` | ✅ |
| B-03 | `02b_media.sql` 在新库重复加列，执行报 1060 | 脚本非幂等，只考虑旧库 | 改为查 `information_schema` + `PREPARE/EXECUTE` 的幂等脚本；新库由 `02_content.sql` 直接建列 | `268e1dc`（`sql/02b_media.sql`） | ✅ |
| B-04 | `docs/开发文档/开发文档-成员B.md` 缺失；媒体字段、`/files/media`、分类必填等契约未进接口文档 | 文档未随代码同步 | 新建成员 B 开发文档；接口文档补 §6/§7/§8/§9 的媒体、审核、分类、上传说明 | `268e1dc` | ✅ |
| B-05 | 分类软删除后同名分类无法重建（唯一键仍占用名称） | `(parent_id, name)` 唯一键不区分 `deleted` | 增加生成列 `active_name = IF(deleted=0,name,NULL)`，唯一键改 `(parent_id, active_name)`；新库写进 `02_content.sql`，旧库用 `02c_category_reuse.sql` 迁移 | `268e1dc` + `02c` | ✅ |
| B-06 | `04_seed_b.sql` 写死用户自增 id，换库后作者/审核人对不上 | 种子依赖 `id=1/2` | 改为按 `username` 查 `@creator_id/@reviewer_id`，文章、审核流水、通知统一引用变量 | `268e1dc` | ✅ |
| B-07 | 集成测试断言固定标题/昵称/用户 id，换种子就红 | 测试与开发库数据耦合 | 改为先查询一条现有数据再断言字段结构；`ArticleMapperIntegrationTest` 不再写死“周末探店/创作者小享” | `268e1dc` | ✅ |
| B-08 | `ArticleService` 顶部注释把审核动作写在错误的类上；审计提到死代码 | 注释随重构过期 | 注释改为“审核动作由 ReviewService 编排、ReviewActionService 执行”；清理 `CategoryApiController` 未使用的 `ArticleStatus` 导入 | `268e1dc`、`6d76e47` | ✅ |

### 2.2 审核台交互问题（v1.0.0 前逐条修复）

| 编号 | 问题与现象 | 根因 | 解决方式 | 提交 | 状态 |
|---|---|---|---|---|---|
| B-09 | 批量通过自己的文章时，“不能审核自己的内容”以列表形式长期挂在页面上，直到刷新 | 批量失败明细写进 `#batch-failures` 内联块，没有自动消失 | 去掉常驻块，失败改为 toast（“成功 X 条，不能审核自己的内容（共 N 条失败）”），2.6s 自动消失 | `63c3025` | ✅ |
| B-10 | 审核台搜索必须按回车，不能边输边出结果 | 搜索是普通表单 GET | 280ms 防抖 AJAX；请求序号防止旧响应覆盖新结果；列表用 DOM 重建、总数/空态/URL 同步；保留回车与无 JS 回退 | `6f36b5f` | ✅ |
| B-11 | “批量驳回”被挤到第二行，与“批量通过”不在同一排 | 工具栏 `flex-wrap: wrap`，搜索占满整行 | 工具栏拆两行：搜索独占一行，分类 + 全选 + 两个按钮放 `.review-toolbar-row`，按钮 32px 紧凑样式，不再换行 | `a6db191` | ✅ |
| B-12 | 全选只有一个裸复选框，没有文字说明 | 用 `label.qx-icon-btn` 包了一个 checkbox | 改成 `label.review-checkall` + `<span>全选</span>`，点文字也能勾；保留半选态 | `7b13c31` | ✅ |
| B-13 | 审核台分类筛选只列两级，深层分类选不到 | JSP 只 loop 了 root + children | `AdminPageController` 传扁平化的全树（最多 5 级），按 level 输出缩进选项 | `5b7cce9` | ✅ |
| B-14 | 分类页父级下拉只列 `level<5`；在 5 级分类上点“+”会静默建到根 | 选项里没有当前父级 id，`select.value` 赋值失败回落 0 | 父级选项按树重建；5 级行不再渲染“+”按钮，事件处理里也加 `level>=5` 兜底 | `5b7cce9` | ✅ |
| B-15 | 分类启停/删除/保存每次都整页刷新，慢 | 处理完直接 `location.reload()` | 改为重新取 tree、渲染 tbody；父级下拉同步重建；操作全程无跳页 | `42eaee1` | ✅ |
| B-16 | 分类上移/下移没有过渡，行直接跳 | 整页刷新，无动画 | 重排后对单元格做 300ms `translateY` 补间（`<tr>` 本身不能可靠 transform）；`prefers-reduced-motion` 下跳过 | `6b29cd0` | ✅ |
| B-17 | 停用分类没有任何确认，误点即生效 | 直接 PUT | 启用中的分类点“停用”先 `QX.confirm`，取消不发请求；启用方向不弹 | `a75ee0f` | ✅ |

### 2.3 上传与大文件

| 编号 | 问题与现象 | 根因 | 解决方式 | 提交 | 状态 |
|---|---|---|---|---|---|
| B-18 | 视频上传“偶发失败”，日志是 `FileSizeLimitExceededException: 20971520 bytes` | Servlet multipart 上限 20MB，业务 `MAX_VIDEO` 也是 20MB，>20MB 在解析阶段直接 500 | 容器 20→210MB / 请求 25→220MB；业务视频 20→200MB；新增 `MaxUploadSizeExceededException` → 413「视频不能超过 200MB」；文档同步 | `df0fe68` | ✅ |
| B-19 | 上传视频/图片、保存草稿、提交审核时没有加载反馈，像卡死 | 全部 `fetch` 等待，按钮只置灰 | 新增 `QX.busy`（遮罩 + spinner + 文案）与 `QX.upload`（XHR 上传进度）；编辑器视频/图片、保存、提交、头像上传接入 | `4b55525` | ✅ |
| B-20 | 播放视频时日志刷 `ClientAbortException`，并二次报 `No converter ... video/mp4` | 浏览器 Range 请求/拖进度条主动断开；异常被当未知异常写 JSON，响应已是 `video/mp4` | `ClientAbortException` 单独处理：只记 debug、不写响应；pom 增加 `tomcat-catalina`（provided）用于识别类型 | `df0fe68` | ✅ |

### 2.4 B 模块收尾项（v1.0.1 已全部关闭）

| 编号 | 问题与现象 | 根因 | 建议解决方式 | 位置 | 状态 |
|---|---|---|---|---|---|
| B-21 | 审核详情只渲染标题/正文/自动封面，图片/视频帖的 `mediaUrls` 完全没显示，审核者等于盲审 | `reviews.js` 的 `renderDetail` 未处理媒体字段 | `renderDetail` 读取 `mediaType/mediaUrls`：图片 2 列网格、视频 `<video controls>`；无媒体才回退色块封面；新增 `.review-media-*` 样式 | `1699308`；实测图片以 1254×1254 渲染 | ✅ |
| B-22 | 审核队列页面固定 `size=30`，没有翻页控件，第 31 条以后看不到 | `AdminPageController` 写死 30，JSP 无 pager | 新增 `page` 参数（30/页），计算总页数并对越界回落到最后一页；JSP 加“上一页 / 下一页”，保留 `keyword/categoryId`；搜索重置回第 1 页 | `c66d077`；36 条待审 → 2 页，第 2 页 6 条 | ✅ |
| B-23 | README 安装顺序没写 `02b/02c` 的“已有库升级”路径 | 只写了新库顺序 | README 补“已有库升级”：`02b_media.sql`（幂等）+ `02c_category_reuse.sql`，注明可重复执行 | `76f6307` | ✅ |
| B-24 | `docs/开发文档/开发文档-成员B.md` 的建库顺序漏 `03_social.sql` | B 文档写于 C 合并前 | 顺序改为 `01_core → 02_content → 03_social → 04_seed → 04_seed_b → 05_creator_permissions` | `3754418` | ✅ |

---

## 3. 模块 C：互动、关注与分发

Issue #2 的 4 个必修项全部关闭：

| 编号 | 问题与现象 | 根因 | 解决方式 | 提交 | 状态 |
|---|---|---|---|---|---|
| C-01 | “取消收藏”按钮显示乱码 `å\x8F\x96...`；未分类也乱码 | `s-card.jspf` 是被 `<%@ include %>` 的片段，缺 `pageEncoding`，Tomcat 按 ISO-8859-1 解码 UTF-8 文件 | 文件末尾补 `<%@ page pageEncoding="UTF-8" %>`；同目录其它 `.jspf` 本来都有 | `9c656eb` | ✅ |
| C-02 | 社交按钮文字是深灰色、字号变小，在封面上看不清 | `.s-card` 的样式优先级覆盖了按钮自身颜色 | 提高社交按钮选择器优先级，恢复白字与 12px | `35a685c` | ✅ |
| C-03 | 详情页关注状态永远显示“未关注”，已关注的作者也是 | 详情 VO 没回填 `followedAuthor` | `InteractionQueryServiceImpl` 按当前用户查询关注关系并回填；未登录为 false | `d52981f` | ✅ |
| C-04 | 自己的文章详情/弹层也显示“关注”按钮 | 前端只判断登录，没有判断 `authorId == 当前用户` | 详情与弹层在作者是自己时隐藏关注按钮（模板 + `feed.js` 双处） | `f920d08` | ✅ |
| C-05 | 社交表有数据后重跑 `04_seed_b.sql` 报 **1451**：`DELETE FROM article` 被 `article_like/article_favorite/comment/reader_feedback` 外键挡住 | C 的表对 `article` 是 `ON DELETE RESTRICT`；B 的种子只删 `article_review/article/category` | 种子开头 `SET FOREIGN_KEY_CHECKS=0`，清 `article_like/article_favorite/comment/reader_feedback/user_follow` 后再删文章/分类，删完立即恢复 `=1` 再插入 | `c3c851c`；插入赞/藏/评后重跑成功，互动表清零 | ✅ |
| C-06 | 关注/收藏页（以及发现页）信息流只占左侧约 3 列，右侧一大片空白 | `.feed` 用 CSS 多列；6 条内容 / 5 列被均衡成 2/2/2，只用了 3 列 | 改 CSS Grid：桌面 5 列、≤1199 三列、手机两列；`.feed-card` 改为 `min-width:0` | `8ec7726`（共享 `b.css`） | ✅ |

---

## 4. 跨模块 / 工程问题

| 编号 | 问题与现象 | 根因 | 解决方式 | 证据 | 状态 |
|---|---|---|---|---|---|
| S-01 | B 曾直接修改 A 的 `SpringMvcConfig/AuthPageController/me.jsp/register.jsp/PermissionCatalog/pom.xml` 等共享文件 | 个人分支直接改共享文件 | A 合并时逐项复核并记录为 Issue #1 P1-10；此后规则：共享文件 owner 合并，其他人提 PR，合并前先 `git pull main` | `docs/其他/issue-feat-b-article.md` §2 P1-10 | ✅（流程） |
| S-02 | 全站下拉是原生 `<select>`，弹层高度不可控、选项多时很长，样式也不统一 | 浏览器原生 popup 无法用 CSS 限高 | 新增通用 `.qx-picker`：原生 select 保留提交、隐藏展示；trigger + 240px 滚动弹层；支持键盘、外部点击关闭、dialog 内挂载；修掉“内部滚动被当页面滚动关闭” | `57d736d`、`f053d80` | ✅ |
| S-03 | 上传、保存等长操作没有统一反馈，各页面各写各的 | 缺公共 loading 组件 | `QX.busy` + `QX.upload` 统一遮罩与进度；B 的编辑器、A 的头像上传接入 | `4b55525` | ✅ |
| S-04 | 没有 CI/CD，合并前只能本机跑；发版手工打 war | 仓库无流水线 | `.github/workflows/ci.yml`：MySQL service + 跑全部 SQL + `mvn test` + 打包 artifact；`v*` tag 触发 Release 并上传 war | `63e0eb0`、Actions 两次 success、Release `v1.0.0` | ✅ |
| S-05 | 本机联调反复踩环境坑：18080 被占、缺 `common/db.properties` 导致 16 个 Spring 上下文错误、日志在 `target/cargo/.../logs` | 本机环境与仓库默认不一致 | 统一用 18081 避让；`db.properties` 从 example 复制；排查先看 `qingxiang.log` 尾部；已写入开发规范/上手步骤 | 本机实测 | ✅（记录） |

---

## 5. M1 明确接受、不修的问题

| 编号 | 问题 | 结论 |
|---|---|---|
| B-25 | 视频只校验扩展名与 16 字节 `ftyp/EBML` 头，不做完整容器/转码校验 | M1 可接受，答辩时说明“只做文件头与大小校验，转码不在范围” |
| B-26 | API 时间字段序列化为无时区字符串，接口文档示例带 `+08:00` | 可选优化；演示与前端格式化不受影响，M1 不阻塞 |

---

## 6. 解决过程时间线

| 阶段 | 主要工作 | 关键提交 |
|---|---|---|
| 1 骨架与账号 | Spring 容器、登录注册、RBAC、AOP；注册后自动登录、账号页能力卡片 | `1f47c66`、`b17a454` |
| 2 内容与媒体 | B 的文章/多媒体、状态机、分类树；A 代修建表标点；A 账号中心 + 401 顺序 | `28a80f6`、`1c52d5e`、`1a28f9c`、`7fbc252` |
| 3 社交闭环 | C 的点赞/收藏/评论/关注/通知；A 补通知读取；C 修乱码、颜色、关注状态、自己的关注按钮 | `1aecdab`…`a4250f2`、`1d6ca2f`、`9c656eb`…`f920d08` |
| 4 审核台/分类 | B 补齐审核台、分类管理、SQL 幂等、种子去固定 id、测试去固定数据 | `268e1dc` |
| 5 集成审查与逐问题修复 | A 审计后按“一个问题一个提交”拆成 15 个提交：搜索、工具栏、全选、分类动效/确认/无刷新/全层级、下拉组件、通知红点/已读、信息流栅格、批量 toast、上传遮罩、滚动修复、视频上限 | `57d736d`…`df0fe68` |
| 6 CI/CD 与发版 | GitHub Actions 构建/测试/发布；`v1.0.0` tag + Release（含 `qingxiang.war`） | `63e0eb0`、`v1.0.0` |
| 7 遗留收尾 | 审核媒体/分页、导航权限、README/成员B文档、种子外键、无用导入；45 条问题全部关闭 | `0fa3a4f`、`1699308`、`c66d077`、`76f6307`、`3754418`、`c3c851c`、`6d76e47` |
| 8 v1.1.0 动态权限 | 老师追加动态权限：`user_permission` 逐条授权、账号与权限页、操作日志查询、自助改密；改自己权限原地换票；表格列宽与「输入即筛」规范统一到全站后台 | `6cfc0da` … `c023618`、`v1.1.0` |

---

## 7. 验证与交付证据

| 项 | 结果 |
|---|---|
| 单元 + 集成测试 | `mvn test`：**170 tests，0 failures，0 errors**（2026-12-04 16:30，21.463 s，v1.1.0） |
| 接口/权限实测 | 审核 approve 200 → 重复 409；批量部分成功；无 CSRF 403；creator 调审核 403；匿名 401 |
| 页面实测 | `/admin/reviews`、`/admin/categories`、`/discover`、`/notifications` 均 200；1440/1210/758/390 四档宽度检查无溢出；侧栏分类入口按 `category:manage` 显示 |
| 上传实测 | 26MB mp4 → 200（1.19s）；205MB → 413「视频不能超过 200MB」；Range 中断后日志 0 ERROR |
| 审核媒体实测 | 图片帖详情渲染 `.review-media-grid`，图片 naturalWidth=1254；文本帖仍走色块封面 |
| 审核分页实测 | 造 36 条待审：第 1 页 30 条、第 2 页 6 条，pager 显示 `1 / 2`、`2 / 2`，翻页保留筛选 |
| 种子重跑实测 | 临时库插入赞/藏/评后重跑 `04_seed_b.sql`：成功，点赞/评论清零，无 1451 |
| CI | 八次运行全部 success：`main` push 与 `v1.0.0`/`v1.0.1`/`v1.1.0` 三个 tag（后者触发 release job） |
| 发版 | Release `v1.0.0` / `v1.0.1` / `v1.1.0`，资产 `qingxiang.war` 依次 21,656,644 / 21,657,650 / 21,723,688 字节 |
| 动态权限实测 | reader 授 `article:review` → 旧会话 401、重登 200；收回自己的 `user:manage` 403；收回最后一名管理者 400；reader 调管理接口 403；改密 400/200/401；停用不填理由 400 |

---

## 8. 结论

- 49 条问题 **全部关闭**（49/49），无未关闭、无部分解决项；M1 主链路（发文章 → 审核 → 发布 → 点赞/评论/关注 → 通知）闭环。
- v1.1.0 增量（跨模块重构由组长一人执行）：动态权限、账号与权限、操作日志查询、自助改密；新增 A-11~A-14 四条问题均已关闭。
- v1.0.1 收尾重点：审核详情不再盲审、队列可分页、分类入口权限码正确、种子可重复执行、文档安装步骤完整。
- 另有 2 条 M1 明确接受项（视频只校验文件头、API 时间无时区），见 §5，不阻塞交付。
