package com.qingxiang.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.ArticleQuery;
import com.qingxiang.dto.BatchReviewRequest;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.enums.ReviewAction;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.ArticleMapper;
import com.qingxiang.util.PageUtil;
import com.qingxiang.vo.ArticleDetailVO;
import com.qingxiang.vo.BatchResultVO;
import com.qingxiang.vo.ReviewItemVO;
import com.qingxiang.vo.ReviewLogVO;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 审核工作台的读取与编排：队列、详情、单条动作、批量动作。
 */
@Service
public class ReviewService {

    private final ArticleMapper articleMapper;
    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final ReviewActionService actionService;
    private final ReviewBatchRunner batchRunner;

    public ReviewService(ArticleMapper articleMapper,
                         ArticleService articleService,
                         CategoryService categoryService,
                         ReviewActionService actionService,
                         ReviewBatchRunner batchRunner) {
        this.articleMapper = articleMapper;
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.actionService = actionService;
        this.batchRunner = batchRunner;
    }

    public PageResult<ReviewItemVO> queue(ArticleQuery query) {
        query.setPage(PageUtil.page(query.getPage()));
        query.setSize(PageUtil.size(query.getSize()));
        if (query.getKeyword() != null) {
            query.setKeyword(query.getKeyword().trim());
        }
        List<Long> categoryIds = query.getCategoryId() == null
                ? null : categoryService.descendantIds(query.getCategoryId());
        if (query.getCategoryId() != null && categoryIds.isEmpty()) {
            return PageResult.empty(query.getPage(), query.getSize());
        }
        Page<ReviewItemVO> page = new Page<>(query.getPage(), query.getSize());
        articleMapper.selectReviewQueue(page, query, categoryIds);
        return PageResult.of(page);
    }

    public ArticleDetailVO detail(Long id, LoginUser reviewer) {
        ArticleDetailVO detail = articleService.detail(id, reviewer);
        List<ReviewLogVO> logs = articleMapper.selectReviewLogs(id);
        for (ReviewLogVO log : logs) {
            try {
                log.setActionLabel(ReviewAction.parse(log.getAction()).label());
            } catch (IllegalArgumentException e) {
                log.setActionLabel(log.getAction());
            }
        }
        detail.setReviewLogs(logs);
        return detail;
    }

    public Map<String, Object> approve(Long id, LoginUser reviewer) {
        return actionService.approve(id, reviewer);
    }

    public Map<String, Object> reject(Long id, String reason, LoginUser reviewer) {
        return actionService.reject(id, reason, reviewer);
    }

    public Map<String, Object> unpublish(Long id, String reason, LoginUser reviewer) {
        return actionService.unpublish(id, reason, reviewer);
    }

    public Map<String, Object> republish(Long id, LoginUser reviewer) {
        return actionService.republish(id, reviewer);
    }

    public BatchResultVO batch(BatchReviewRequest request, LoginUser reviewer) {
        ReviewAction action;
        try {
            action = ReviewAction.parse(request.getAction());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, e.getMessage());
        }
        if (!action.batchAllowed()) {
            throw new BusinessException(400, "批量接口不支持该动作");
        }
        if ((action == ReviewAction.REJECT || action == ReviewAction.UNPUBLISH)
                && (request.getReason() == null || request.getReason().isBlank())) {
            throw new BusinessException(400, "请填写理由");
        }
        return batchRunner.run(request.getIds(), action, request.getReason(), reviewer);
    }
}
