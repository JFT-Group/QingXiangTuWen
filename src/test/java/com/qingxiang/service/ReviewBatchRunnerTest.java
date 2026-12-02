package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.enums.ReviewAction;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.vo.BatchResultVO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewBatchRunnerTest {

    private final LoginUser reviewer = new LoginUser(1L, "reviewer", "审核员", 3L, "REVIEWER", 0,
            Set.of("article:review", "article:batch"));

    @Test
    void partialSuccessKeepsFailures() {
        ReviewActionService actionService = mock(ReviewActionService.class);
        ReviewBatchRunner runner = new ReviewBatchRunner(actionService);
        when(actionService.approve(1L, reviewer)).thenReturn(Map.of("id", 1L));
        when(actionService.approve(2L, reviewer))
                .thenThrow(new BusinessException(409, "该内容已被处理"));
        when(actionService.approve(3L, reviewer)).thenReturn(Map.of("id", 3L));

        BatchResultVO result = runner.run(List.of(1L, 2L, 3L), ReviewAction.APPROVE, "", reviewer);

        assertEquals(2, result.getSuccessCount());
        assertEquals(1, result.getFailCount());
        assertEquals(2L, result.getFailures().get(0).getId());
        assertEquals("该内容已被处理", result.getFailures().get(0).getMessage());
    }

    @Test
    void duplicateIdsAreProcessedOnce() {
        ReviewActionService actionService = mock(ReviewActionService.class);
        ReviewBatchRunner runner = new ReviewBatchRunner(actionService);
        when(actionService.approve(1L, reviewer)).thenReturn(Map.of("id", 1L));
        when(actionService.approve(2L, reviewer)).thenReturn(Map.of("id", 2L));

        BatchResultVO result = runner.run(List.of(1L, 1L, 2L), ReviewAction.APPROVE, "", reviewer);

        assertEquals(2, result.getSuccessCount());
        verify(actionService, times(1)).approve(1L, reviewer);
        verify(actionService, times(1)).approve(2L, reviewer);
    }
}
