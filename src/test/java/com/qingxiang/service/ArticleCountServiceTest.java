package com.qingxiang.service;

import com.qingxiang.config.SpringConfig;
import com.qingxiang.vo.ArticleCountVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 计数原子更新集成测试；事务回滚，不影响演示数据。
 */
@SpringJUnitConfig(SpringConfig.class)
@Transactional
class ArticleCountServiceTest {

    @Autowired
    private ArticleCountService articleCountService;

    /** 点赞 +1 后再 -1，回到原计数 */
    @Test
    void increaseThenDecreaseLikeRestoresOriginalCount() {
        ArticleCountVO before = articleCountService.counts(4L);
        assertNotNull(before.getLikeCount());

        ArticleCountVO increased = articleCountService.increaseLike(4L);
        assertEquals(before.getLikeCount() + 1, increased.getLikeCount());

        ArticleCountVO decreased = articleCountService.decreaseLike(4L);
        assertEquals(before.getLikeCount(), decreased.getLikeCount());
    }

    /** 收藏 +1 后再 -1，回到原计数 */
    @Test
    void increaseThenDecreaseFavoriteRestoresOriginalCount() {
        ArticleCountVO before = articleCountService.counts(4L);
        assertNotNull(before.getFavoriteCount());

        ArticleCountVO increased = articleCountService.increaseFavorite(4L);
        assertEquals(before.getFavoriteCount() + 1, increased.getFavoriteCount());

        ArticleCountVO decreased = articleCountService.decreaseFavorite(4L);
        assertEquals(before.getFavoriteCount(), decreased.getFavoriteCount());
    }

    /** 评论 +1 后再 -1，回到原计数 */
    @Test
    void increaseThenDecreaseCommentRestoresOriginalCount() {
        Integer before = articleCountService.commentCount(4L);
        assertNotNull(before);

        Integer increased = articleCountService.increaseComment(4L);
        assertEquals(before + 1, increased);

        Integer decreased = articleCountService.decreaseComment(4L);
        assertEquals(before, decreased);
    }
}
