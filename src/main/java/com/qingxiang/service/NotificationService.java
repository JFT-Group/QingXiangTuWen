package com.qingxiang.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.PageResult;
import com.qingxiang.entity.Notification;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.NotificationMapper;
import com.qingxiang.util.PageUtil;
import com.qingxiang.vo.NotificationVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * A 模块约定的通知入口。B/C 只调用它，不直接写 notification 表。
 * 自己操作自己不发通知。
 */
@Service
public class NotificationService {

    private final NotificationMapper notificationMapper;

    public NotificationService(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void notify(Long receiverId, Long actorId, String type,
                       String targetType, Long targetId, String content) {
        if (receiverId == null || receiverId.equals(actorId)) {
            return;
        }
        Notification notification = new Notification();
        notification.setReceiverId(receiverId);
        notification.setActorId(actorId);
        notification.setType(type);
        notification.setTargetType(targetType);
        notification.setTargetId(targetId == null ? 0L : targetId);
        notification.setContent(content == null ? "" : content);
        notification.setIsRead(0);
        notificationMapper.insert(notification);
    }

    /**
     * 接收者的通知分页，按时间倒序；type 为空不筛选，顺带补上点击跳转地址。
     */
    public PageResult<NotificationVO> list(Long receiverId, Integer page, Integer size,
                                           boolean unreadOnly, String type) {
        Page<NotificationVO> pageObj = new Page<>(PageUtil.page(page), PageUtil.size(size));
        notificationMapper.selectPageByReceiver(pageObj, receiverId, unreadOnly, type);
        pageObj.getRecords().forEach(this::fillLink);
        return PageResult.of(pageObj);
    }

    /** 未读数 */
    public int unreadCount(Long receiverId) {
        return notificationMapper.countUnread(receiverId);
    }

    /** 单条已读；不属于自己的通知按不存在处理 */
    public void markRead(Long id, Long receiverId) {
        if (notificationMapper.markRead(id, receiverId) == 0) {
            throw new BusinessException(404, "通知不存在");
        }
    }

    /** 全部已读，返回本次更新条数 */
    public int markAllRead(Long receiverId) {
        return notificationMapper.markAllRead(receiverId);
    }

    /** 根据目标类型生成站内跳转：关注跳到触发人主页，评论跳到所属文章。 */
    private void fillLink(NotificationVO vo) {
        String targetType = vo.getTargetType();
        if ("COMMENT".equals(targetType)) {
            Long articleId = vo.getRelatedArticleId();
            vo.setLink(articleId != null && articleId > 0 ? "/articles/" + articleId : "/discover");
            return;
        }
        if ("USER".equals(targetType)) {
            Long userId = "FOLLOW".equals(vo.getType()) && vo.getActorId() != null
                    ? vo.getActorId() : vo.getTargetId();
            vo.setLink(userId != null && userId > 0 ? "/users/" + userId : "/discover");
            return;
        }
        Long articleId = vo.getTargetId();
        vo.setLink("ARTICLE".equals(targetType) && articleId != null && articleId > 0
                ? "/articles/" + articleId : "/discover");
    }
}
