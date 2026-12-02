package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.entity.Article;
import com.qingxiang.enums.ArticleStatus;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.ArticleMapper;
import com.qingxiang.mapper.ArticleReviewMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewActionServiceTest {

    private ArticleMapper articleMapper;
    private ArticleReviewMapper reviewMapper;
    private NotificationService notificationService;
    private OperationLogService logService;
    private ReviewActionService service;

    private final LoginUser reviewer = new LoginUser(1L, "reviewer", "审核员", 3L, "REVIEWER", 0,
            Set.of("article:review", "article:unpublish", "article:batch"));

    @BeforeEach
    void setUp() {
        articleMapper = mock(ArticleMapper.class);
        reviewMapper = mock(ArticleReviewMapper.class);
        notificationService = mock(NotificationService.class);
        logService = mock(OperationLogService.class);
        service = new ReviewActionService(articleMapper, reviewMapper, notificationService, logService);
    }

    @Test
    void reviewerCannotApproveOwnContent() {
        Article article = article(10L, 1L, ArticleStatus.PENDING);
        when(articleMapper.selectById(10L)).thenReturn(article);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.approve(10L, reviewer));
        assertEquals(403, e.getStatus());
        verify(articleMapper, never()).updateStatus(any(), anyInt(), anyInt(),
                any(), any());
    }

    @Test
    void approveWritesReviewNotificationAndLog() {
        when(articleMapper.selectById(10L)).thenReturn(article(10L, 2L, ArticleStatus.PENDING));
        when(articleMapper.updateStatus(10L, ArticleStatus.PENDING.code(),
                ArticleStatus.PUBLISHED.code(), null, 1L)).thenReturn(1);

        service.approve(10L, reviewer);

        verify(reviewMapper).insert(any());
        verify(notificationService).notify(eq(2L), eq(1L), eq("ARTICLE_APPROVED"),
                eq("ARTICLE"), eq(10L), anyString());
        verify(logService).record(eq(reviewer), eq("ARTICLE_APPROVE"), eq("ARTICLE"), eq(10L),
                eq("SUCCESS"), any(), any());
    }

    @Test
    void staleApproveGets409() {
        when(articleMapper.selectById(10L)).thenReturn(article(10L, 2L, ArticleStatus.PENDING));
        when(articleMapper.updateStatus(10L, ArticleStatus.PENDING.code(),
                ArticleStatus.PUBLISHED.code(), null, 1L)).thenReturn(0);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.approve(10L, reviewer));
        assertEquals(409, e.getStatus());
    }

    @Test
    void rejectWithoutReasonGets400() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.reject(10L, "  ", reviewer));
        assertEquals(400, e.getStatus());
    }

    @Test
    void unpublishOnlyWorksForPublishedContent() {
        when(articleMapper.selectById(10L)).thenReturn(article(10L, 2L, ArticleStatus.PENDING));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.unpublish(10L, "违规", reviewer));
        assertEquals(409, e.getStatus());
    }

    @Test
    void unpublishWritesReasonAndNotification() {
        when(articleMapper.selectById(10L)).thenReturn(article(10L, 2L, ArticleStatus.PUBLISHED));
        when(articleMapper.updateStatus(10L, ArticleStatus.PUBLISHED.code(),
                ArticleStatus.UNPUBLISHED.code(), "违规", 1L)).thenReturn(1);

        service.unpublish(10L, "违规", reviewer);

        verify(notificationService).notify(eq(2L), eq(1L), eq("ARTICLE_UNPUBLISHED"),
                eq("ARTICLE"), eq(10L), anyString());
    }

    @Test
    void deleteAnonymizesAndNotifies() {
        when(articleMapper.selectById(10L)).thenReturn(article(10L, 2L, ArticleStatus.PUBLISHED));
        when(articleMapper.adminDelete(10L, ArticleStatus.PUBLISHED.code())).thenReturn(1);

        service.delete(10L, "广告", reviewer);

        verify(articleMapper).adminDelete(10L, ArticleStatus.PUBLISHED.code());
        verify(notificationService).notify(eq(2L), eq(1L), eq("ARTICLE_UNPUBLISHED"),
                eq("ARTICLE"), eq(10L), anyString());
    }

    private Article article(long id, long authorId, ArticleStatus status) {
        Article article = new Article();
        article.setId(id);
        article.setAuthorId(authorId);
        article.setTitle("文章");
        article.setContent("<p>正文</p>");
        article.setStatus(status.code());
        article.setDeleted(0);
        return article;
    }
}
