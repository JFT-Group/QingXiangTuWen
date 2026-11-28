package com.qingxiang.mapper;

import com.qingxiang.config.SpringConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 验证唯一键 + INSERT IGNORE 的真实幂等行为；事务回滚，不污染演示数据。
 */
@SpringJUnitConfig(SpringConfig.class)
@Transactional
class ArticleLikeMapperIntegrationTest {

    @Autowired
    private ArticleLikeMapper articleLikeMapper;

    @Autowired
    private ArticleFavoriteMapper articleFavoriteMapper;

    /** 点赞：第一次插入 1，第二次 0，删除后回到 0 */
    @Test
    void likeInsertIsIdempotent() {
        articleLikeMapper.deleteByUserAndArticle(3L, 4L);
        assertEquals(1, articleLikeMapper.insertIgnore(3L, 4L));
        assertEquals(0, articleLikeMapper.insertIgnore(3L, 4L));
        assertEquals(1, articleLikeMapper.countByUserAndArticle(3L, 4L));
        assertEquals(1, articleLikeMapper.deleteByUserAndArticle(3L, 4L));
        assertEquals(0, articleLikeMapper.countByUserAndArticle(3L, 4L));
    }

    /** 收藏：第一次插入 1，第二次 0，删除后回到 0 */
    @Test
    void favoriteInsertIsIdempotent() {
        articleFavoriteMapper.deleteByUserAndArticle(3L, 4L);
        assertEquals(1, articleFavoriteMapper.insertIgnore(3L, 4L));
        assertEquals(0, articleFavoriteMapper.insertIgnore(3L, 4L));
        assertEquals(1, articleFavoriteMapper.countByUserAndArticle(3L, 4L));
        assertEquals(1, articleFavoriteMapper.deleteByUserAndArticle(3L, 4L));
        assertEquals(0, articleFavoriteMapper.countByUserAndArticle(3L, 4L));
    }
}
