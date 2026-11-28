package com.qingxiang.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.PageResult;
import com.qingxiang.entity.Notification;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.NotificationMapper;
import com.qingxiang.vo.NotificationVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通知业务层单元测试：列表跳转地址、未读数、已读。
 */
class NotificationServiceTest {

    private NotificationMapper notificationMapper;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        notificationMapper = mock(NotificationMapper.class);
        service = new NotificationService(notificationMapper);
    }

    /** 列表按目标类型补跳转：文章、评论所属文章、关注触发人 */
    @Test
    void listFillsLinks() {
        when(notificationMapper.selectPageByReceiver(any(), eq(7L), eq(false), any())).thenAnswer(invocation -> {
            Page<NotificationVO> page = invocation.getArgument(0);
            page.setRecords(List.of(
                    notify("LIKE", "ARTICLE", 21L, 5L, 0L),
                    notify("REPLY", "COMMENT", 33L, 5L, 21L),
                    notify("FOLLOW", "USER", 7L, 5L, 0L)));
            page.setTotal(3);
            return page;
        });

        PageResult<NotificationVO> result = service.list(7L, 1, 20, false, null);

        assertEquals(3, result.getTotal());
        assertEquals("/articles/21", result.getList().get(0).getLink());
        assertEquals("/articles/21", result.getList().get(1).getLink());
        assertEquals("/users/5", result.getList().get(2).getLink());
    }

    /** 评论对应文章已被删除时回落到发现页 */
    @Test
    void commentWithoutArticleFallsBack() {
        when(notificationMapper.selectPageByReceiver(any(), eq(7L), eq(true), any())).thenAnswer(invocation -> {
            Page<NotificationVO> page = invocation.getArgument(0);
            page.setRecords(List.of(notify("COMMENT", "COMMENT", 33L, 5L, 0L)));
            page.setTotal(1);
            return page;
        });

        PageResult<NotificationVO> result = service.list(7L, 1, 20, true, null);

        assertEquals("/discover", result.getList().get(0).getLink());
    }

    /** 类型筛选原样传给 Mapper */
    @Test
    void listPassesTypeFilter() {
        when(notificationMapper.selectPageByReceiver(any(), eq(7L), eq(false), eq("LIKE")))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.list(7L, 1, 20, false, "LIKE");

        verify(notificationMapper).selectPageByReceiver(any(), eq(7L), eq(false), eq("LIKE"));
    }

    /** 自己操作自己不写通知 */
    @Test
    void notifySkipsSelf() {
        service.notify(5L, 5L, "LIKE", "ARTICLE", 21L, "x");
        verify(notificationMapper, never()).insert(any(Notification.class));
    }

    /** 通知写入默认未读 */
    @Test
    void notifyInsertsUnread() {
        service.notify(7L, 5L, "LIKE", "ARTICLE", 21L, "x");
        verify(notificationMapper).insert(any(Notification.class));
    }

    /** 未读数委托 Mapper */
    @Test
    void unreadCountDelegates() {
        when(notificationMapper.countUnread(7L)).thenReturn(4);
        assertEquals(4, service.unreadCount(7L));
    }

    /** 已读操作限定接收人 */
    @Test
    void markReadScopesToReceiver() {
        when(notificationMapper.markRead(11L, 7L)).thenReturn(1);
        service.markRead(11L, 7L);
        verify(notificationMapper).markRead(11L, 7L);
    }

    /** 别人的通知按不存在处理 */
    @Test
    void markReadMissingReturns404() {
        when(notificationMapper.markRead(11L, 7L)).thenReturn(0);
        assertThrows(BusinessException.class, () -> service.markRead(11L, 7L));
    }

    /** 全部已读返回更新条数 */
    @Test
    void markAllReadReturnsUpdated() {
        when(notificationMapper.markAllRead(7L)).thenReturn(3);
        assertEquals(3, service.markAllRead(7L));
    }

    private NotificationVO notify(String type, String targetType, Long targetId,
                                  Long actorId, Long relatedArticleId) {
        NotificationVO vo = new NotificationVO();
        vo.setId(1L);
        vo.setType(type);
        vo.setTargetType(targetType);
        vo.setTargetId(targetId);
        vo.setActorId(actorId);
        vo.setRelatedArticleId(relatedArticleId);
        vo.setIsRead(false);
        return vo;
    }
}
