package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.qingxiang.entity.Notification;
import com.qingxiang.vo.NotificationVO;
import org.apache.ibatis.annotations.Param;

/**
 * 站内通知数据访问：列表、未读数、标记已读。
 */
public interface NotificationMapper extends BaseMapper<Notification> {

    /** 接收者的通知分页；unreadOnly 只看未读，type 为空不筛选 */
    IPage<NotificationVO> selectPageByReceiver(IPage<NotificationVO> page,
                                               @Param("receiverId") Long receiverId,
                                               @Param("unreadOnly") boolean unreadOnly,
                                               @Param("type") String type);

    /** 未读数 */
    int countUnread(@Param("receiverId") Long receiverId);

    /** 单条已读；不属于自己返回 0 */
    int markRead(@Param("id") Long id, @Param("receiverId") Long receiverId);

    /** 全部已读 */
    int markAllRead(@Param("receiverId") Long receiverId);
}
