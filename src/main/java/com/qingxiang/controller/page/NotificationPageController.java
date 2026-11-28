package com.qingxiang.controller.page;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.service.NotificationService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.NotificationVO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;

/**
 * 站内通知页面：列表分页、未读数、单条 / 全部已读。
 */
@Controller
public class NotificationPageController {

    private static final int PAGE_SIZE = 20;

    private final NotificationService notificationService;

    /** 注入通知业务层 */
    public NotificationPageController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** 通知列表 */
    @GetMapping("/notifications")
    public String notifications(@RequestParam(defaultValue = "1") Integer page,
                                HttpServletRequest request, Model model) {
        LoginUser viewer = CurrentUser.get();
        PageResult<NotificationVO> notifications =
                notificationService.list(viewer.getId(), page, PAGE_SIZE, false, null);
        long pages = (notifications.getTotal() + PAGE_SIZE - 1) / PAGE_SIZE;
        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", notificationService.unreadCount(viewer.getId()));
        model.addAttribute("pages", pages);
        model.addAttribute("active", "notifications");
        PageSupport.common(model, request);
        return "notifications";
    }
}
