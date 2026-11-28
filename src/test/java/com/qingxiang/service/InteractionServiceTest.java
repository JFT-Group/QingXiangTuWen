package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.ArticleFavoriteMapper;
import com.qingxiang.mapper.ArticleLikeMapper;
import com.qingxiang.vo.ArticleCountVO;
import com.qingxiang.vo.ArticleDetailVO;
import com.qingxiang.vo.FavoriteStateVO;
import com.qingxiang.vo.LikeStateVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 点赞 / 收藏业务层单元测试：幂等、计数、通知、404。
 */
class InteractionServiceTest {

    private ArticleLikeMapper likeMapper;
    private ArticleFavoriteMapper favoriteMapper;
    private ArticleCountService countService;
    private ArticleQueryService articleQueryService;
    private NotificationService notificationService;
    private InteractionService service;

    private final LoginUser reader = new LoginUser(3L, "reader", "阅读者小图", 1L, "READER", 0, Set.of());

    /** 构造 mock，并固定文章 4 为已发布、作者为 2 */
    @BeforeEach
    void setUp() {
        likeMapper = mock(ArticleLikeMapper.class);
        favoriteMapper = mock(ArticleFavoriteMapper.class);
        countService = mock(ArticleCountService.class);
        articleQueryService = mock(ArticleQueryService.class);
        notificationService = mock(NotificationService.class);
        service = new InteractionService(likeMapper, favoriteMapper, countService,
                articleQueryService, notificationService);
        when(articleQueryService.publishedDetail(4L)).thenReturn(article(4L, 2L));
    }

    /** 首次点赞：计数 +1，并通知作者 */
    @Test
    void likeOnceIncrementsAndNotifiesAuthor() {
        when(likeMapper.insertIgnore(3L, 4L)).thenReturn(1);
        when(countService.increaseLike(4L)).thenReturn(new ArticleCountVO(1, 0));

        LikeStateVO result = service.like(4L, reader);

        assertTrue(result.getLiked());
        assertEquals(1, result.getLikeCount());
        verify(notificationService).notify(eq(2L), eq(3L), eq("LIKE"), eq("ARTICLE"), eq(4L),
                eq("阅读者小图 赞了你的《测试文章》"));
    }

    /** 重复点赞：计数不变，不重复通知 */
    @Test
    void duplicateLikeDoesNotIncrementOrNotify() {
        when(likeMapper.insertIgnore(3L, 4L)).thenReturn(0);
        when(countService.counts(4L)).thenReturn(new ArticleCountVO(1, 0));

        LikeStateVO result = service.like(4L, reader);

        assertTrue(result.getLiked());
        assertEquals(1, result.getLikeCount());
        verify(countService, never()).increaseLike(any());
        verify(notificationService, never()).notify(anyLong(), anyLong(), anyString(), anyString(), anyLong(), anyString());
    }

    /** 首次取消点赞：计数 -1 */
    @Test
    void unlikeOnceDecrements() {
        when(likeMapper.deleteByUserAndArticle(3L, 4L)).thenReturn(1);
        when(countService.decreaseLike(4L)).thenReturn(new ArticleCountVO(0, 0));

        LikeStateVO result = service.unlike(4L, reader);

        assertFalse(result.getLiked());
        assertEquals(0, result.getLikeCount());
        verify(countService).decreaseLike(4L);
    }

    /** 重复取消点赞：不再减计数 */
    @Test
    void duplicateUnlikeDoesNotDecrement() {
        when(likeMapper.deleteByUserAndArticle(3L, 4L)).thenReturn(0);
        when(countService.counts(4L)).thenReturn(new ArticleCountVO(0, 0));

        LikeStateVO result = service.unlike(4L, reader);

        assertFalse(result.getLiked());
        assertEquals(0, result.getLikeCount());
        verify(countService, never()).decreaseLike(any());
    }

    /** 自己点赞自己的文章：不通知 */
    @Test
    void selfLikeDoesNotNotify() {
        when(articleQueryService.publishedDetail(4L)).thenReturn(article(4L, 3L));
        when(likeMapper.insertIgnore(3L, 4L)).thenReturn(1);
        when(countService.increaseLike(4L)).thenReturn(new ArticleCountVO(1, 0));

        service.like(4L, reader);

        verify(notificationService, never()).notify(anyLong(), anyLong(), anyString(), anyString(), anyLong(), anyString());
    }

    /** 首次收藏：计数 +1，并通知作者 */
    @Test
    void favoriteOnceIncrementsAndNotifiesAuthor() {
        when(favoriteMapper.insertIgnore(3L, 4L)).thenReturn(1);
        when(countService.increaseFavorite(4L)).thenReturn(new ArticleCountVO(0, 1));

        FavoriteStateVO result = service.favorite(4L, reader);

        assertTrue(result.getFavorited());
        assertEquals(1, result.getFavoriteCount());
        verify(notificationService).notify(eq(2L), eq(3L), eq("FAVORITE"), eq("ARTICLE"), eq(4L),
                eq("阅读者小图 收藏了你的《测试文章》"));
    }

    /** 重复收藏：计数不变，不重复通知 */
    @Test
    void duplicateFavoriteDoesNotIncrementOrNotify() {
        when(favoriteMapper.insertIgnore(3L, 4L)).thenReturn(0);
        when(countService.counts(4L)).thenReturn(new ArticleCountVO(0, 1));

        FavoriteStateVO result = service.favorite(4L, reader);

        assertTrue(result.getFavorited());
        assertEquals(1, result.getFavoriteCount());
        verify(countService, never()).increaseFavorite(any());
        verify(notificationService, never()).notify(anyLong(), anyLong(), anyString(), anyString(), anyLong(), anyString());
    }

    /** 首次取消收藏：计数 -1 */
    @Test
    void unfavoriteOnceDecrements() {
        when(favoriteMapper.deleteByUserAndArticle(3L, 4L)).thenReturn(1);
        when(countService.decreaseFavorite(4L)).thenReturn(new ArticleCountVO(0, 0));

        FavoriteStateVO result = service.unfavorite(4L, reader);

        assertFalse(result.getFavorited());
        assertEquals(0, result.getFavoriteCount());
        verify(countService).decreaseFavorite(4L);
    }

    /** 重复取消收藏：不再减计数 */
    @Test
    void duplicateUnfavoriteDoesNotDecrement() {
        when(favoriteMapper.deleteByUserAndArticle(3L, 4L)).thenReturn(0);
        when(countService.counts(4L)).thenReturn(new ArticleCountVO(0, 0));

        FavoriteStateVO result = service.unfavorite(4L, reader);

        assertFalse(result.getFavorited());
        assertEquals(0, result.getFavoriteCount());
        verify(countService, never()).decreaseFavorite(any());
    }

    /** 非已发布文章：写关系前返回 404 */
    @Test
    void nonPublishedArticleReturns404BeforeWritingRelation() {
        when(articleQueryService.publishedDetail(99L))
                .thenThrow(new BusinessException(404, "内容不存在或已删除"));

        assertThrows(BusinessException.class, () -> service.like(99L, reader));
        verifyNoInteractions(likeMapper);
        verify(notificationService, never()).notify(anyLong(), anyLong(), anyString(), anyString(), anyLong(), anyString());
    }

    private ArticleDetailVO article(Long id, Long authorId) {
        ArticleDetailVO detail = new ArticleDetailVO();
        detail.setId(id);
        detail.setAuthorId(authorId);
        detail.setTitle("测试文章");
        return detail;
    }
}
