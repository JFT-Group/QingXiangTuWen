package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.enums.ReviewAction;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.vo.BatchResultVO;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;

/**
 * 批量审核：逐条独立事务，返回成功数与失败明细。
 */
@Service
public class ReviewBatchRunner {

    private final ReviewActionService actionService;

    public ReviewBatchRunner(ReviewActionService actionService) {
        this.actionService = actionService;
    }

    public BatchResultVO run(List<Long> ids, ReviewAction action, String reason, LoginUser reviewer) {
        BatchResultVO result = new BatchResultVO();
        for (Long id : new LinkedHashSet<>(ids)) {
            try {
                switch (action) {
                    case APPROVE -> actionService.approve(id, reviewer);
                    case REJECT -> actionService.reject(id, reason, reviewer);
                    case UNPUBLISH -> actionService.unpublish(id, reason, reviewer);
                    case DELETE -> actionService.delete(id, reason, reviewer);
                    default -> throw new BusinessException(400, "不支持的批量动作");
                }
                result.success();
            } catch (BusinessException e) {
                result.failure(id, e.getMessage());
            } catch (Exception e) {
                result.failure(id, "处理失败，请稍后重试");
            }
        }
        return result;
    }
}
