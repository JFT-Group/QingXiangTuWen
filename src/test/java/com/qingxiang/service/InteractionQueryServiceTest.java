package com.qingxiang.service;

import com.qingxiang.mapper.ArticleFavoriteMapper;
import com.qingxiang.mapper.ArticleLikeMapper;
import com.qingxiang.mapper.UserFollowMapper;
import com.qingxiang.vo.ArticleDetailVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 详情互动状态回填测试：游客保持 false，登录用户按关系表回填。
 */
class InteractionQueryServiceTest {

    private ArticleLikeMapper likeMapper;
    private ArticleFavoriteMapper favoriteMapper;
    private UserFollowMapper followMapper;
    private InteractionQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        likeMapper = mock(ArticleLikeMapper.class);
        favoriteMapper = mock(ArticleFavoriteMapper.class);
        followMapper = mock(UserFollowMapper.class);
        service = new InteractionQueryServiceImpl(likeMapper, favoriteMapper, followMapper);
    }

    /** 未登录：不查库，liked / favorited / followedAuthor 保持 false */
    @Test
    void anonymousViewerKeepsDefaultFalse() {
        ArticleDetailVO detail = detail(4L, 2L);

        service.fillState(detail, null);

        assertFalse(detail.getLiked());
        assertFalse(detail.getFavorited());
        assertFalse(detail.getFollowedAuthor());
        verifyNoInteractions(likeMapper, favoriteMapper, followMapper);
    }

    /** 登录用户：按点赞 / 收藏关系回填 */
    @Test
    void loggedInViewerGetsLikedAndFavoritedState() {
        ArticleDetailVO detail = detail(4L, 2L);
        when(likeMapper.countByUserAndArticle(3L, 4L)).thenReturn(1);
        when(favoriteMapper.countByUserAndArticle(3L, 4L)).thenReturn(0);

        service.fillState(detail, 3L);

        assertTrue(detail.getLiked());
        assertFalse(detail.getFavorited());
    }

    /** 已关注作者：详情回填 followedAuthor=true */
    @Test
    void followedAuthorIsFilled() {
        ArticleDetailVO detail = detail(4L, 2L);
        when(followMapper.countByFollowerAndFollowee(3L, 2L)).thenReturn(1);

        service.fillState(detail, 3L);

        assertTrue(detail.getFollowedAuthor());
    }

    /** 看自己的文章：不查关注关系，followedAuthor=false */
    @Test
    void ownArticleIsNotFollowed() {
        ArticleDetailVO detail = detail(4L, 3L);

        service.fillState(detail, 3L);

        assertFalse(detail.getFollowedAuthor());
        verify(followMapper, never()).countByFollowerAndFollowee(3L, 3L);
    }

    private ArticleDetailVO detail(Long id, Long authorId) {
        ArticleDetailVO detail = new ArticleDetailVO();
        detail.setId(id);
        detail.setAuthorId(authorId);
        return detail;
    }
}
