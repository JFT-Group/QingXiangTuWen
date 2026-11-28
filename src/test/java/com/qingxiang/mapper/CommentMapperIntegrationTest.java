package com.qingxiang.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.config.SpringConfig;
import com.qingxiang.entity.Comment;
import com.qingxiang.vo.AdminCommentVO;
import com.qingxiang.vo.CommentVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 评论 SQL 集成测试：一级分页、批量回复、治理筛选、连带逻辑删除。
 * 事务回滚，不污染演示数据。
 */
@SpringJUnitConfig(SpringConfig.class)
@Transactional
class CommentMapperIntegrationTest {

    @Autowired
    private CommentMapper commentMapper;

    /** 一级评论 + 回复能按两次查询组装 */
    @Test
    void topLevelAndRepliesQueriedWithoutNPlusOne() {
        Long parentId = insertComment(4L, 3L, 0L, "一级评论", 1, 0);
        Long replyId = insertComment(4L, 2L, parentId, "一条回复", 1, 0);

        Page<CommentVO> page = new Page<>(1, 10);
        commentMapper.selectTopLevelPage(page, 4L);
        assertTrue(page.getRecords().stream().anyMatch(item -> item.getId().equals(parentId)));

        List<CommentVO> replies = commentMapper.selectRepliesByParentIds(List.of(parentId));
        assertTrue(replies.stream().anyMatch(item -> item.getId().equals(replyId)));
    }

    /** 后台治理可按状态筛选 */
    @Test
    void adminPageFiltersByStatus() {
        Long hiddenId = insertComment(4L, 3L, 0L, "待隐藏评论", 0, 0);

        Page<AdminCommentVO> page = new Page<>(1, 10);
        commentMapper.selectAdminPage(page, null, 0, 4L);

        assertTrue(page.getRecords().stream().anyMatch(item -> item.getId().equals(hiddenId)));
    }

    /** 删除一级评论会连带回复 */
    @Test
    void softDeleteTopLevelAlsoDeletesReplies() {
        Long parentId = insertComment(4L, 3L, 0L, "待删除一级", 1, 0);
        Long replyId = insertComment(4L, 2L, parentId, "待删除回复", 1, 0);

        assertEquals(2, commentMapper.softDeleteWithReplies(parentId));
        assertEquals(1, commentMapper.selectById(parentId).getDeleted());
        assertEquals(1, commentMapper.selectById(replyId).getDeleted());
    }

    private Long insertComment(Long articleId, Long userId, Long parentId,
                               String content, int status, int deleted) {
        Comment comment = new Comment();
        comment.setArticleId(articleId);
        comment.setUserId(userId);
        comment.setParentId(parentId);
        comment.setContent(content);
        comment.setStatus(status);
        comment.setDeleted(deleted);
        commentMapper.insert(comment);
        return comment.getId();
    }
}
