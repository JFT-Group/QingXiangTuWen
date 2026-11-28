package com.qingxiang.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.CommentCreateRequest;
import com.qingxiang.dto.CommentStatusRequest;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.entity.Comment;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.CommentMapper;
import com.qingxiang.vo.AdminCommentVO;
import com.qingxiang.vo.ArticleDetailVO;
import com.qingxiang.vo.CommentVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 评论业务层单元测试：字数、敏感词、层级、删除权限、计数、通知、治理。
 */
class CommentServiceTest {

    private CommentMapper commentMapper;
    private ArticleQueryService articleQueryService;
    private ArticleCountService articleCountService;
    private NotificationService notificationService;
    private OperationLogService operationLogService;
    private CommentService service;

    private final LoginUser reader = new LoginUser(3L, "reader", "阅读者小图", 1L, "READER", 0, Set.of());
    private final LoginUser creator = new LoginUser(2L, "creator", "创作者小享", 2L, "CREATOR", 0, Set.of());
    private final LoginUser reviewer = new LoginUser(1L, "reviewer", "审核员小轻", 3L, "REVIEWER", 0,
            Set.of("comment:manage"));

    @BeforeEach
    void setUp() {
        commentMapper = mock(CommentMapper.class);
        articleQueryService = mock(ArticleQueryService.class);
        articleCountService = mock(ArticleCountService.class);
        notificationService = mock(NotificationService.class);
        operationLogService = mock(OperationLogService.class);
        service = new CommentService(commentMapper, articleQueryService, articleCountService,
                notificationService, operationLogService);
        when(articleQueryService.publishedDetail(4L)).thenReturn(article(4L, 2L));
        when(articleQueryService.authorIdOf(4L)).thenReturn(2L);
    }

    /** 空内容被拒绝 */
    @Test
    void blankContentRejected() {
        CommentCreateRequest request = new CommentCreateRequest();
        request.setContent("   ");
        assertThrows(BusinessException.class, () -> service.create(4L, reader, request));
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    /** 敏感词被拒绝 */
    @Test
    void sensitiveContentRejected() {
        CommentCreateRequest request = new CommentCreateRequest();
        request.setContent("加微信");
        assertThrows(BusinessException.class, () -> service.create(4L, reader, request));
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    /** 超长评论被拒绝 */
    @Test
    void tooLongContentRejected() {
        CommentCreateRequest request = new CommentCreateRequest();
        request.setContent("a".repeat(501));
        assertThrows(BusinessException.class, () -> service.create(4L, reader, request));
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    /** 一级评论成功：计数 +1，通知文章作者 */
    @Test
    void topLevelCommentCreatesCountAndNotifiesAuthor() {
        CommentCreateRequest request = request("写得很清楚", 0L);
        when(commentMapper.insert(any(Comment.class))).thenAnswer(inv -> {
            inv.getArgument(0, Comment.class).setId(100L);
            return 1;
        });
        when(commentMapper.selectVoById(100L)).thenReturn(commentVO(100L, 0L));

        CommentVO result = service.create(4L, reader, request);

        assertNotNull(result);
        verify(articleCountService).increaseComment(4L);
        verify(notificationService).notify(eq(2L), eq(3L), eq("COMMENT"), eq("ARTICLE"), eq(4L),
                contains("评论了你的"));
    }

    /** 回复成功：通知被回复人 */
    @Test
    void replyNotifiesParentAuthor() {
        Comment parent = comment(100L, 4L, 2L, 0L, 1);
        when(commentMapper.selectById(100L)).thenReturn(parent);
        CommentCreateRequest request = request("谢谢支持", 100L);
        when(commentMapper.insert(any(Comment.class))).thenAnswer(inv -> {
            inv.getArgument(0, Comment.class).setId(101L);
            return 1;
        });
        when(commentMapper.selectVoById(101L)).thenReturn(commentVO(101L, 100L));

        service.create(4L, reader, request);

        verify(notificationService).notify(eq(2L), eq(3L), eq("REPLY"), eq("COMMENT"), eq(100L),
                contains("回复了你的评论"));
    }

    /** 回复的父评论必须是同文章一级评论 */
    @Test
    void replyToSecondLevelRejected() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 2L, 50L, 1));
        CommentCreateRequest request = request("回复", 100L);
        assertThrows(BusinessException.class, () -> service.create(4L, reader, request));
    }

    /** 自己评论自己的文章不通知 */
    @Test
    void selfCommentDoesNotNotify() {
        when(articleQueryService.publishedDetail(4L)).thenReturn(article(4L, 3L));
        CommentCreateRequest request = request("自己的文章", 0L);
        when(commentMapper.insert(any(Comment.class))).thenAnswer(inv -> {
            inv.getArgument(0, Comment.class).setId(100L);
            return 1;
        });
        when(commentMapper.selectVoById(100L)).thenReturn(commentVO(100L, 0L));

        service.create(4L, reader, request);

        verify(notificationService, never()).notify(anyLong(), anyLong(), anyString(), anyString(), anyLong(), anyString());
    }

    /** 评论作者可删除自己的评论 */
    @Test
    void commentAuthorCanDelete() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 3L, 0L, 1));
        when(commentMapper.countVisibleTree(100L)).thenReturn(1);
        when(commentMapper.softDeleteWithReplies(100L)).thenReturn(1);

        service.delete(100L, reader);

        verify(articleCountService).decreaseCommentBy(4L, 1);
    }

    /** 文章作者可删除自己文章下的评论 */
    @Test
    void articleAuthorCanDelete() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 4L, 0L, 1));
        when(commentMapper.countVisibleTree(100L)).thenReturn(1);
        when(commentMapper.softDeleteWithReplies(100L)).thenReturn(1);

        service.delete(100L, creator);

        verify(articleCountService).decreaseCommentBy(4L, 1);
    }

    /** 审核者可删除并写日志 */
    @Test
    void reviewerCanDeleteAndLogs() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 4L, 0L, 1));
        when(commentMapper.countVisibleTree(100L)).thenReturn(1);
        when(commentMapper.softDeleteWithReplies(100L)).thenReturn(1);

        service.delete(100L, reviewer);

        verify(articleCountService).decreaseCommentBy(4L, 1);
        verify(operationLogService).record(eq(reviewer), eq("COMMENT_DELETE"), eq("COMMENT"),
                eq(100L), eq("SUCCESS"), anyString(), anyString());
    }

    /** 其他用户不能删除 */
    @Test
    void otherUserCannotDelete() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 4L, 0L, 1));
        assertThrows(BusinessException.class, () -> service.delete(100L, reader));
    }

    /** 删除一级评论按可见评论数回退 */
    @Test
    void deleteTopLevelUsesVisibleTreeCount() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 3L, 0L, 1));
        when(commentMapper.countVisibleTree(100L)).thenReturn(3);
        when(commentMapper.softDeleteWithReplies(100L)).thenReturn(3);

        service.delete(100L, reader);

        verify(articleCountService).decreaseCommentBy(4L, 3);
    }

    /** 隐藏一级评论按可见数量回退并写日志 */
    @Test
    void hideTopLevelUpdatesCountAndLogs() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 3L, 0L, 1));
        when(commentMapper.countVisibleTree(100L)).thenReturn(2);
        when(commentMapper.updateStatusWithReplies(100L, 0)).thenReturn(2);

        CommentStatusRequest request = status("HIDDEN", "含广告");
        service.updateStatus(100L, reviewer, request);

        verify(articleCountService).decreaseCommentBy(4L, 2);
        verify(operationLogService).record(eq(reviewer), eq("COMMENT_HIDE"), eq("COMMENT"),
                eq(100L), eq("SUCCESS"), eq("含广告"), anyString());
    }

    /** 恢复一级评论按未删数量回加 */
    @Test
    void restoreTopLevelUpdatesCount() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 3L, 0L, 0));
        when(commentMapper.countTree(100L)).thenReturn(2);
        when(commentMapper.updateStatusWithReplies(100L, 1)).thenReturn(2);

        service.updateStatus(100L, reviewer, status("VISIBLE", null));

        verify(articleCountService).increaseCommentBy(4L, 2);
    }

    /** 非法状态被拒绝 */
    @Test
    void invalidStatusRejected() {
        when(commentMapper.selectById(100L)).thenReturn(comment(100L, 4L, 3L, 0L, 1));
        assertThrows(BusinessException.class,
                () -> service.updateStatus(100L, reviewer, status("BAD", null)));
    }

    /** 后台治理列表走真实分页参数 */
    @Test
    void adminListReturnsPage() {
        when(commentMapper.selectAdminPage(any(), eq("广告"), eq(1), eq(4L)))
                .thenReturn(new Page<AdminCommentVO>(1, 10));
        assertNotNull(service.adminList("广告", "VISIBLE", 4L, 1, 10));
        verify(commentMapper).selectAdminPage(any(), eq("广告"), eq(1), eq(4L));
    }

    private CommentCreateRequest request(String content, Long parentId) {
        CommentCreateRequest request = new CommentCreateRequest();
        request.setContent(content);
        request.setParentId(parentId);
        return request;
    }

    private CommentStatusRequest status(String status, String reason) {
        CommentStatusRequest request = new CommentStatusRequest();
        request.setStatus(status);
        request.setReason(reason);
        return request;
    }

    private ArticleDetailVO article(Long id, Long authorId) {
        ArticleDetailVO detail = new ArticleDetailVO();
        detail.setId(id);
        detail.setAuthorId(authorId);
        detail.setTitle("测试文章");
        return detail;
    }

    private Comment comment(Long id, Long articleId, Long userId, Long parentId, int status) {
        Comment comment = new Comment();
        comment.setId(id);
        comment.setArticleId(articleId);
        comment.setUserId(userId);
        comment.setParentId(parentId);
        comment.setStatus(status);
        comment.setDeleted(0);
        comment.setContent("测试评论");
        return comment;
    }

    private CommentVO commentVO(Long id, Long parentId) {
        CommentVO vo = new CommentVO();
        vo.setId(id);
        vo.setParentId(parentId);
        return vo;
    }
}
