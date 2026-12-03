package com.qingxiang.controller.page;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.service.NotificationService;
import com.qingxiang.util.CurrentUser;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 页面公共模型：左侧索引的未读通知红点。
 *
 * <p>只对 page 包生效，API 响应不受影响；未登录时返回 0，避免匿名页多查一次库。</p>
 */
@ControllerAdvice(basePackages = "com.qingxiang.controller.page")
public class NavModelAdvice {

    private final NotificationService notificationService;

    public NavModelAdvice(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute("navUnreadCount")
    public int navUnreadCount() {
        LoginUser user = CurrentUser.get();
        return user == null ? 0 : notificationService.unreadCount(user.getId());
    }
}
