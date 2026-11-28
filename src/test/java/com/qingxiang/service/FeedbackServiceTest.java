package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.ReaderFeedbackMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 减少推荐业务层单元测试：已发布校验、幂等、取消。
 */
class FeedbackServiceTest {

    private ReaderFeedbackMapper readerFeedbackMapper;
    private ArticleQueryService articleQueryService;
    private FeedbackService service;

    private final LoginUser reader = new LoginUser(3L, "reader", "阅读者小图", 1L, "READER", 0, Set.of());

    @BeforeEach
    void setUp() {
        readerFeedbackMapper = mock(ReaderFeedbackMapper.class);
        articleQueryService = mock(ArticleQueryService.class);
        service = new FeedbackService(readerFeedbackMapper, articleQueryService);
    }

    /** 已发布文章可以减少推荐 */
    @Test
    void addFeedback() {
        when(articleQueryService.isPublished(4L)).thenReturn(true);
        service.add(reader, 4L);
        verify(readerFeedbackMapper).insertIgnore(3L, 4L);
    }

    /** 未发布 / 不存在文章 404 */
    @Test
    void addFeedbackRejectsUnpublished() {
        when(articleQueryService.isPublished(4L)).thenReturn(false);
        assertThrows(BusinessException.class, () -> service.add(reader, 4L));
        verify(readerFeedbackMapper, never()).insertIgnore(anyLong(), anyLong());
    }

    /** 取消减少推荐 */
    @Test
    void removeFeedback() {
        service.remove(reader, 4L);
        verify(readerFeedbackMapper).deleteByUserAndArticle(3L, 4L);
    }
}
