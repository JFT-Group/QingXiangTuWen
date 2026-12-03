-- ============================================================
-- 轻享图文 · 模块 B 种子数据（分类 + 演示文章 + 审核流水）
-- 执行顺序：01_core.sql -> 02_content.sql -> 03_social.sql -> 04_seed.sql -> 本文件 -> 05_creator_permissions.sql
-- ============================================================
SET NAMES utf8mb4;
USE qingxiang;

SET @creator_id = (SELECT id FROM sys_user WHERE username = 'creator' AND deleted = 0 LIMIT 1);
SET @reviewer_id = (SELECT id FROM sys_user WHERE username = 'reviewer' AND deleted = 0 LIMIT 1);

-- 先清 C 的互动数据，否则 article_like/favorite/comment/reader_feedback 的
-- ON DELETE RESTRICT 会让 DELETE FROM article 报 1451。
SET FOREIGN_KEY_CHECKS = 0;
DELETE FROM article_like;
DELETE FROM article_favorite;
DELETE FROM comment;
DELETE FROM reader_feedback;
DELETE FROM user_follow;
DELETE FROM article_review;
DELETE FROM article;
DELETE FROM category;
SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO category (id, parent_id, name, level, sort, status) VALUES
    (1, 0, '美食', 1, 1, 1),
    (2, 0, '旅行', 1, 2, 1),
    (3, 0, '数码', 1, 3, 1),
    (4, 0, '阅读', 1, 4, 1),
    (5, 1, '探店', 2, 1, 1),
    (6, 1, '家常菜', 2, 2, 1),
    (7, 2, '城市漫步', 2, 1, 1),
    (8, 2, '山野', 2, 2, 1),
    (9, 3, '效率工具', 2, 1, 1),
    (10, 3, '摄影', 2, 2, 1),
    (11, 4, '书单', 2, 1, 1),
    (12, 4, '随笔', 2, 2, 1);

-- 作者与审核人按用户名解析，不依赖固定自增 id。
INSERT INTO article
    (id, author_id, category_id, title, content, content_type, cover_color, status,
     reject_reason, submit_time, review_time, reviewer_id, publish_time,
     like_count, favorite_count, comment_count, version, deleted, create_time, update_time)
VALUES
    (1, @creator_id, 5, '周末探店：藏在巷子里的面包房',
     '<p>拐进巷子的时候先闻到黄油味。玻璃柜里只剩三只可颂，老板娘说周末下午两点前基本就卖完了。</p><p>推荐：海盐可颂、无花果酸种。店不大，适合一个人坐窗边发呆。</p>',
     'HTML', '#15803d', 2, NULL, '2026-11-15 09:20:00', '2026-11-15 10:05:00', @reviewer_id,
     '2026-11-15 10:05:00', 42, 8, 5, 0, 0, '2026-11-15 09:00:00', '2026-11-15 10:05:00'),
    (2, @creator_id, 6, '一个人住的第三年，我把厨房变成了实验室',
     '<p>从只会煮面到现在能在一小时内做三菜一汤，最大的变化不是厨艺，是开始愿意为自己花时间。</p><h3>常做的三道菜</h3><ul><li>番茄牛腩：周末炖一锅，分装冷冻</li><li>葱油拌面：十分钟解决晚饭</li><li>烤时蔬：切块、撒盐、进烤箱</li></ul>',
     'HTML', '#b91c1c', 2, NULL, '2026-11-13 18:10:00', '2026-11-13 19:30:00', @reviewer_id,
     '2026-11-13 19:30:00', 31, 6, 3, 0, 0, '2026-11-13 17:40:00', '2026-11-13 19:30:00'),
    (3, @creator_id, 7, '城市漫步：从旧码头走到日落',
     '<p>没有做攻略，只沿着河岸一直走。旧仓库改成了书店，门口停着一辆卖咖啡的自行车。</p><blockquote>城市最好的部分，往往不在导航推荐里。</blockquote>',
     'HTML', '#1d4ed8', 2, NULL, '2026-11-11 16:20:00', '2026-11-11 17:00:00', @reviewer_id,
     '2026-11-11 17:00:00', 27, 4, 2, 0, 0, '2026-11-11 15:50:00', '2026-11-11 17:00:00'),
    (4, @creator_id, 9, '把桌面收拾干净后，我多出了半小时',
     '<p>不是极简主义，只是把每天要用的东西放在伸手就够得到的地方。</p><p>清掉桌面上所有线材，只留一个充电座；把待办写在纸上而不是贴在屏幕边；每天下班前花三分钟复位。</p>',
     'HTML', '#6d28d9', 2, NULL, '2026-11-09 08:30:00', '2026-11-09 09:10:00', @reviewer_id,
     '2026-11-09 09:10:00', 19, 3, 1, 0, 0, '2026-11-09 08:00:00', '2026-11-09 09:10:00'),
    (5, @creator_id, 5, '未命名', '<p>刚写了个开头：最近发现一家只做手冲的小店。</p>', 'HTML', '#0f766e', 0,
     NULL, NULL, NULL, NULL, NULL, 0, 0, 0, 0, 0, '2026-11-18 21:10:00', '2026-11-18 21:10:00'),
    (6, @creator_id, 8, '在山里住两晚，手机信号只有一格',
     '<p>民宿在半山腰，晚上只有虫鸣。第一晚很不习惯，第二晚开始觉得安静是种奢侈品。</p><p>带了相机却没拍几张，大部分时间在发呆。</p>',
     'HTML', '#a16207', 1, NULL, '2026-11-19 09:40:00', NULL, NULL, NULL, 0, 0, 0, 0, 0,
     '2026-11-18 22:00:00', '2026-11-19 09:40:00'),
    (7, @creator_id, 9, '某品牌的年度好物清单',
     '<p>这是一篇测试驳回状态的文章，内容包含未标注的推广信息。</p>',
     'HTML', '#1d4ed8', 3, '含未标注的广告信息，请补充利益相关声明后重新提交。',
     '2026-11-17 11:00:00', '2026-11-17 11:20:00', @reviewer_id, NULL, 0, 0, 0, 0, 0,
     '2026-11-17 10:30:00', '2026-11-17 11:20:00'),
    (8, @creator_id, 12, '关于早起的一点偏见',
     '<p>这是一篇测试下架状态的文章。</p>',
     'HTML', '#6d28d9', 4, '内容与分类不符，调整后可重新提交审核。',
     '2026-11-16 08:00:00', '2026-11-16 09:00:00', @reviewer_id, '2026-11-16 09:00:00', 0, 0, 0, 0, 0,
     '2026-11-16 07:30:00', '2026-11-16 09:00:00');

INSERT INTO article_review (article_id, reviewer_id, action, reason, from_status, to_status, create_time) VALUES
    (7, @reviewer_id, 'REJECT', '含未标注的广告信息，请补充利益相关声明后重新提交。', 1, 3, '2026-11-17 11:20:00'),
    (8, @reviewer_id, 'UNPUBLISH', '内容与分类不符，调整后可重新提交审核。', 2, 4, '2026-11-16 09:00:00');

-- 演示通知：审核结果（如果 A 的 notification 表存在）
INSERT INTO notification (receiver_id, actor_id, type, target_type, target_id, content, is_read, create_time) VALUES
    (@creator_id, @reviewer_id, 'ARTICLE_REJECTED', 'ARTICLE', 7, '你的文章《某品牌的年度好物清单》未通过审核：含未标注的广告信息。', 0, '2026-11-17 11:20:00'),
    (@creator_id, @reviewer_id, 'ARTICLE_UNPUBLISHED', 'ARTICLE', 8, '你的文章《关于早起的一点偏见》已被下架：内容与分类不符。', 0, '2026-11-16 09:00:00');
