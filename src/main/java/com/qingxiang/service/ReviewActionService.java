package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.entity.Article;
import com.qingxiang.entity.ArticleReview;
import com.qingxiang.enums.ArticleStatus;
import com.qingxiang.enums.ReviewAction;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.ArticleMapper;
import com.qingxiang.mapper.ArticleReviewMapper;
import com.qingxiang.state.ArticleStateMachine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * 单条审核动作。每个方法独立事务，批量处理时一条失败不影响其他条。
 */
@Service
public class ReviewActionService {

    private final ArticleMapper articleMapper;
    private final ArticleReviewMapper reviewMapper;
    private final NotificationService notificationService;
    private final OperationLogService operationLogService;

    public ReviewActionService(ArticleMapper articleMapper,
                               ArticleReviewMapper reviewMapper,
                               NotificationService notificationService,
                               OperationLogService operationLogService) {
        this.articleMapper = articleMapper;
        this.reviewMapper = reviewMapper;
        this.notificationService = notificationService;
        this.operationLogService = operationLogService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Map<String, Object> approve(Long id, LoginUser reviewer) {
        Article article = requireReviewable(id, reviewer);
        ArticleStatus from = ArticleStatus.of(article.getStatus());
        if (!ArticleStateMachine.canApprove(from)) {
            throw new BusinessException(409, "该内容已被处理");
        }
        updateStatus(id, from, ArticleStatus.PUBLISHED, null, reviewer.getId());
        afterAction(article, reviewer, ReviewAction.APPROVE, null,
                ArticleStatus.PENDING, ArticleStatus.PUBLISHED);
        notificationService.notify(article.getAuthorId(), reviewer.getId(),
                "ARTICLE_APPROVED", "ARTICLE", id,
                "你的文章《" + article.getTitle() + "》已通过审核");
        operationLogService.record(reviewer, "ARTICLE_APPROVE", "ARTICLE", id,
                "SUCCESS", null, article.getTitle());
        return Map.of("id", id, "status", ArticleStatus.PUBLISHED.name());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Map<String, Object> reject(Long id, String reason, LoginUser reviewer) {
        String cleanReason = requireReason(reason);
        Article article = requireReviewable(id, reviewer);
        ArticleStatus from = ArticleStatus.of(article.getStatus());
        if (!ArticleStateMachine.canReject(from)) {
            throw new BusinessException(409, "该内容已被处理");
        }
        updateStatus(id, from, ArticleStatus.REJECTED, cleanReason, reviewer.getId());
        afterAction(article, reviewer, ReviewAction.REJECT, cleanReason,
                ArticleStatus.PENDING, ArticleStatus.REJECTED);
        notificationService.notify(article.getAuthorId(), reviewer.getId(),
                "ARTICLE_REJECTED", "ARTICLE", id,
                "你的文章《" + article.getTitle() + "》未通过审核：" + cleanReason);
        operationLogService.record(reviewer, "ARTICLE_REJECT", "ARTICLE", id,
                "SUCCESS", cleanReason, article.getTitle());
        return Map.of("id", id, "status", ArticleStatus.REJECTED.name());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Map<String, Object> unpublish(Long id, String reason, LoginUser reviewer) {
        String cleanReason = requireReason(reason);
        Article article = requireReviewable(id, reviewer);
        ArticleStatus from = ArticleStatus.of(article.getStatus());
        if (!ArticleStateMachine.canUnpublish(from)) {
            throw new BusinessException(409, "只有已发布的内容可以下架");
        }
        updateStatus(id, from, ArticleStatus.UNPUBLISHED, cleanReason, reviewer.getId());
        afterAction(article, reviewer, ReviewAction.UNPUBLISH, cleanReason,
                ArticleStatus.PUBLISHED, ArticleStatus.UNPUBLISHED);
        notificationService.notify(article.getAuthorId(), reviewer.getId(),
                "ARTICLE_UNPUBLISHED", "ARTICLE", id,
                "你的文章《" + article.getTitle() + "》已被下架：" + cleanReason);
        operationLogService.record(reviewer, "ARTICLE_UNPUBLISH", "ARTICLE", id,
                "SUCCESS", cleanReason, article.getTitle());
        return Map.of("id", id, "status", ArticleStatus.UNPUBLISHED.name());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Map<String, Object> republish(Long id, LoginUser reviewer) {
        Article article = requireReviewable(id, reviewer);
        ArticleStatus from = ArticleStatus.of(article.getStatus());
        if (!ArticleStateMachine.canRepublish(from)) {
            throw new BusinessException(409, "只有已下架的内容可以重新上架");
        }
        updateStatus(id, from, ArticleStatus.PUBLISHED, null, reviewer.getId());
        afterAction(article, reviewer, ReviewAction.REPUBLISH, null,
                ArticleStatus.UNPUBLISHED, ArticleStatus.PUBLISHED);
        notificationService.notify(article.getAuthorId(), reviewer.getId(),
                "ARTICLE_APPROVED", "ARTICLE", id,
                "你的文章《" + article.getTitle() + "》已重新上架");
        operationLogService.record(reviewer, "ARTICLE_REPUBLISH", "ARTICLE", id,
                "SUCCESS", null, article.getTitle());
        return Map.of("id", id, "status", ArticleStatus.PUBLISHED.name());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public Map<String, Object> delete(Long id, String reason, LoginUser reviewer) {
        Article article = articleMapper.selectById(id);
        if (article == null || Integer.valueOf(1).equals(article.getDeleted())) {
            throw new BusinessException(404, "内容不存在或已删除");
        }
        String cleanReason = reason == null || reason.isBlank() ? "违规内容" : requireReason(reason);
        ArticleStatus from = ArticleStatus.of(article.getStatus());
        int updated = articleMapper.adminDelete(id, from.code());
        if (updated == 0) {
            throw new BusinessException(409, "该内容已被处理");
        }
        afterAction(article, reviewer, ReviewAction.DELETE, cleanReason, from, from);
        notificationService.notify(article.getAuthorId(), reviewer.getId(),
                "ARTICLE_UNPUBLISHED", "ARTICLE", id,
                "你的文章《" + article.getTitle() + "》因违规已被删除：" + cleanReason);
        operationLogService.record(reviewer, "ARTICLE_DELETE", "ARTICLE", id,
                "SUCCESS", cleanReason, article.getTitle());
        return Map.of("id", id, "status", "DELETED");
    }

    private Article requireReviewable(Long id, LoginUser reviewer) {
        Article article = articleMapper.selectById(id);
        if (article == null || Integer.valueOf(1).equals(article.getDeleted())) {
            throw new BusinessException(404, "内容不存在或已删除");
        }
        if (article.getAuthorId().equals(reviewer.getId())) {
            throw new BusinessException(403, "不能审核自己的内容");
        }
        return article;
    }

    private void updateStatus(Long id, ArticleStatus from, ArticleStatus to,
                              String reason, Long reviewerId) {
        int updated = articleMapper.updateStatus(id, from.code(), to.code(), reason, reviewerId);
        if (updated == 0) {
            throw new BusinessException(409, "该内容已被处理");
        }
    }

    private void afterAction(Article article, LoginUser reviewer, ReviewAction action,
                             String reason, ArticleStatus from, ArticleStatus to) {
        ArticleReview review = new ArticleReview();
        review.setArticleId(article.getId());
        review.setReviewerId(reviewer.getId());
        review.setAction(action.name());
        review.setReason(reason);
        review.setFromStatus(from.code());
        review.setToStatus(to.code());
        reviewMapper.insert(review);
    }

    private String requireReason(String raw) {
        String reason = raw == null ? "" : raw.trim();
        if (reason.isEmpty()) {
            throw new BusinessException(400, "请填写理由");
        }
        if (reason.length() > 500) {
            throw new BusinessException(400, "理由最多 500 字");
        }
        return reason;
    }
}
