package com.qingxiang.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.CommentCreateRequest;
import com.qingxiang.dto.CommentStatusRequest;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.entity.Comment;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.CommentMapper;
import com.qingxiang.util.PageUtil;
import com.qingxiang.util.SensitiveWordFilter;
import com.qingxiang.vo.AdminCommentVO;
import com.qingxiang.vo.ArticleDetailVO;
import com.qingxiang.vo.CommentVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 评论业务层：
 * 列表（一级分页 + 批量回复）、发表、回复、删除、治理、计数、通知、日志。
 */
@Service
public class CommentService {

    private static final int CONTENT_MAX = 500;

    private final CommentMapper commentMapper;
    private final ArticleQueryService articleQueryService;
    private final ArticleCountService articleCountService;
    private final NotificationService notificationService;
    private final OperationLogService operationLogService;

    /** 注入评论 Mapper、文章查询、计数、通知与日志 */
    public CommentService(CommentMapper commentMapper,
                          ArticleQueryService articleQueryService,
                          ArticleCountService articleCountService,
                          NotificationService notificationService,
                          OperationLogService operationLogService) {
        this.commentMapper = commentMapper;
        this.articleQueryService = articleQueryService;
        this.articleCountService = articleCountService;
        this.notificationService = notificationService;
        this.operationLogService = operationLogService;
    }

    /**
     * 文章评论列表：一级评论分页，再批量查回复，避免 N+1。
     */
    public PageResult<CommentVO> list(Long articleId, Integer page, Integer size) {
        if (!articleQueryService.isPublished(articleId)) {
            throw new BusinessException(404, "内容不存在或已删除");
        }
        int safePage = PageUtil.page(page);
        int safeSize = PageUtil.size(size);
        Page<CommentVO> pageObj = new Page<>(safePage, safeSize);
        commentMapper.selectTopLevelPage(pageObj, articleId);
        List<CommentVO> records = pageObj.getRecords();
        if (!records.isEmpty()) {
            List<Long> parentIds = records.stream().map(CommentVO::getId).toList();
            Map<Long, List<CommentVO>> replyMap = commentMapper.selectRepliesByParentIds(parentIds)
                    .stream()
                    .collect(Collectors.groupingBy(CommentVO::getParentId));
            records.forEach(item -> item.setReplies(replyMap.getOrDefault(item.getId(), List.of())));
        }
        return PageResult.of(pageObj);
    }

    /**
     * 发表评论或回复：校验文章、字数、敏感词、父评论层级，插入后计数并通知。
     */
    @Transactional(rollbackFor = Exception.class)
    public CommentVO create(Long articleId, LoginUser user, CommentCreateRequest request) {
        ArticleDetailVO article = articleQueryService.publishedDetail(articleId);
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException(400, "评论内容不能为空");
        }
        if (content.length() > CONTENT_MAX) {
            throw new BusinessException(400, "评论 1-500 字");
        }
        if (SensitiveWordFilter.contains(content)) {
            throw new BusinessException(400, "内容包含敏感词");
        }

        long parentId = request.getParentId() == null ? 0L : request.getParentId();
        Comment parent = null;
        if (parentId != 0) {
            parent = requireComment(parentId);
            if (!Objects.equals(parent.getArticleId(), articleId)) {
                throw new BusinessException(400, "父评论不属于该文章");
            }
            if (parent.getParentId() == null || parent.getParentId() != 0) {
                throw new BusinessException(400, "只支持一层回复");
            }
            if (!Integer.valueOf(1).equals(parent.getStatus())) {
                throw new BusinessException(400, "只能回复可见的一级评论");
            }
        }

        Comment comment = new Comment();
        comment.setArticleId(articleId);
        comment.setUserId(user.getId());
        comment.setParentId(parentId);
        comment.setContent(content);
        comment.setStatus(1);
        comment.setDeleted(0);
        commentMapper.insert(comment);
        articleCountService.increaseComment(articleId);

        if (parentId == 0) {
            notifyAuthor(article.getAuthorId(), user, "COMMENT", "ARTICLE", articleId,
                    user.getNickname() + " 评论了你的《" + article.getTitle() + "》");
        } else {
            notifyAuthor(parent.getUserId(), user, "REPLY", "COMMENT", parentId,
                    user.getNickname() + " 回复了你的评论");
        }
        return commentMapper.selectVoById(comment.getId());
    }

    /**
     * 删除评论：评论作者、文章作者、审核者可删；一级评论连带回复，并按可见数量回退计数。
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long commentId, LoginUser operator) {
        Comment comment = requireComment(commentId);
        Long articleAuthor = articleQueryService.authorIdOf(comment.getArticleId());
        boolean reviewer = operator.hasPermission("comment:manage");
        boolean commentAuthor = Objects.equals(comment.getUserId(), operator.getId());
        boolean articleOwner = Objects.equals(articleAuthor, operator.getId());
        if (!commentAuthor && !articleOwner && !reviewer) {
            throw new BusinessException(403, "无权删除该评论");
        }

        int visibleCount = comment.getParentId() != null && comment.getParentId() == 0
                ? commentMapper.countVisibleTree(commentId)
                : (Integer.valueOf(1).equals(comment.getStatus()) ? 1 : 0);
        int affected = comment.getParentId() != null && comment.getParentId() == 0
                ? commentMapper.softDeleteWithReplies(commentId)
                : commentMapper.softDeleteById(commentId);
        if (affected > 0 && visibleCount > 0) {
            articleCountService.decreaseCommentBy(comment.getArticleId(), visibleCount);
        }
        if (reviewer) {
            operationLogService.record(operator, "COMMENT_DELETE", "COMMENT", commentId,
                    "SUCCESS", "审核者删除", comment.getContent());
        }
    }

    /**
     * 审核者评论治理列表：关键词、状态、文章筛选。
     */
    public PageResult<AdminCommentVO> adminList(String keyword, String status, Long articleId,
                                                Integer page, Integer size) {
        Integer statusCode = parseStatus(status);
        String kw = keyword == null ? null : keyword.trim();
        if (kw != null && kw.length() > 100) {
            kw = kw.substring(0, 100);
        }
        int safePage = PageUtil.page(page);
        int safeSize = PageUtil.size(size);
        Page<AdminCommentVO> pageObj = new Page<>(safePage, safeSize);
        commentMapper.selectAdminPage(pageObj, kw, statusCode, articleId);
        return PageResult.of(pageObj);
    }

    /**
     * 隐藏 / 恢复评论：一级评论连带回复，计数随可见状态增减，写操作日志。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateStatus(Long commentId, LoginUser operator,
                                            CommentStatusRequest request) {
        Comment comment = requireComment(commentId);
        int target = parseRequiredStatus(request.getStatus());
        int current = comment.getStatus() == null ? 1 : comment.getStatus();
        String targetName = target == 1 ? "VISIBLE" : "HIDDEN";
        if (current == target) {
            return Map.of("id", commentId, "status", targetName);
        }

        boolean topLevel = comment.getParentId() != null && comment.getParentId() == 0;
        int amount = target == 0
                ? (topLevel ? commentMapper.countVisibleTree(commentId)
                            : (current == 1 ? 1 : 0))
                : (topLevel ? commentMapper.countTree(commentId) : 1);
        int affected = topLevel
                ? commentMapper.updateStatusWithReplies(commentId, target)
                : commentMapper.updateStatusById(commentId, target);
        if (affected > 0 && amount > 0) {
            if (target == 1) {
                articleCountService.increaseCommentBy(comment.getArticleId(), amount);
            } else {
                articleCountService.decreaseCommentBy(comment.getArticleId(), amount);
            }
        }
        operationLogService.record(operator, target == 1 ? "COMMENT_RESTORE" : "COMMENT_HIDE",
                "COMMENT", commentId, "SUCCESS", request.getReason(), comment.getContent());
        return Map.of("id", commentId, "status", targetName);
    }

    /** 查询未删除评论；不存在返回 404 */
    private Comment requireComment(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || Integer.valueOf(1).equals(comment.getDeleted())) {
            throw new BusinessException(404, "评论不存在或已删除");
        }
        return comment;
    }

    /** 可选状态筛选：空返回 null，非法 400 */
    private Integer parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return parseRequiredStatus(status);
    }

    /** 必填状态：VISIBLE=1，HIDDEN=0，非法 400 */
    private int parseRequiredStatus(String status) {
        if ("VISIBLE".equalsIgnoreCase(status)) {
            return 1;
        }
        if ("HIDDEN".equalsIgnoreCase(status)) {
            return 0;
        }
        throw new BusinessException(400, "状态参数不合法");
    }

    /** 通知接收者；接收者为空或自己操作自己时跳过 */
    private void notifyAuthor(Long receiverId, LoginUser actor, String type,
                              String targetType, Long targetId, String content) {
        if (receiverId == null || receiverId.equals(actor.getId())) {
            return;
        }
        notificationService.notify(receiverId, actor.getId(), type, targetType, targetId, content);
    }
}
