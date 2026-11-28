package com.qingxiang.service;

import com.qingxiang.mapper.ArticleFavoriteMapper;
import com.qingxiang.mapper.ArticleLikeMapper;
import com.qingxiang.vo.ArticleDetailVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 详情互动状态回填测试：游客保持 false，登录用户按关系表回填。
 */
class InteractionQueryServiceTest {

    private ArticleLikeMapper likeMapper;
    private ArticleFavoriteMapper favoriteMapper;
    private InteractionQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        likeMapper = mock(ArticleLikeMapper.class);
        favoriteMapper = mock(ArticleFavoriteMapper.class);
        service = new InteractionQueryServiceImpl(likeMapper, favoriteMapper);
    }

    /** 未登录：不查库，liked / favorited 保持 false */
    @Test
    void anonymousViewerKeepsDefaultFalse() {
        ArticleDetailVO detail = detail(4L);

        service.fillState(detail, null);

        assertFalse(detail.getLiked());
        assertFalse(detail.getFavorited());
        verifyNoInteractions(likeMapper, favoriteMapper);
    }

    /** 登录用户：按点赞 / 收藏关系回填 */
    @Test
    void loggedInViewerGetsLikedAndFavoritedState() {
        ArticleDetailVO detail = detail(4L);
        when(likeMapper.countByUserAndArticle(3L, 4L)).thenReturn(1);
        when(favoriteMapper.countByUserAndArticle(3L, 4L)).thenReturn(0);

        service.fillState(detail, 3L);

        assertTrue(detail.getLiked());
        assertFalse(detail.getFavorited());
    }

    private ArticleDetailVO detail(Long id) {
        ArticleDetailVO detail = new ArticleDetailVO();
        detail.setId(id);
        return detail;
    }
}
