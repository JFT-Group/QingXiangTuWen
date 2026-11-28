package com.qingxiang.controller.api;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.Result;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.NotificationService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.NotificationVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 站内通知 API：列表、未读数、单条已读、全部已读。
 */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationApiController {

    private final NotificationService notificationService;

    /** 注入通知业务层 */
    public NotificationApiController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** 我的通知列表 */
    @GetMapping
    public Result<PageResult<NotificationVO>> list(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            @RequestParam(required = false, defaultValue = "false") boolean unreadOnly,
            @RequestParam(required = false) String type) {
        LoginUser user = requireLogin();
        return Result.ok(notificationService.list(user.getId(), page, size, unreadOnly, type));
    }

    /** 未读数 */
    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount() {
        LoginUser user = requireLogin();
        return Result.ok(Map.of("count", notificationService.unreadCount(user.getId())));
    }

    /** 单条已读 */
    @PutMapping("/{id}/read")
    public Result<Map<String, Object>> read(@PathVariable Long id) {
        LoginUser user = requireLogin();
        notificationService.markRead(id, user.getId());
        return Result.ok(Map.of("id", id, "isRead", true));
    }

    /** 全部已读 */
    @PutMapping("/read-all")
    public Result<Map<String, Object>> readAll() {
        LoginUser user = requireLogin();
        int updated = notificationService.markAllRead(user.getId());
        return Result.ok(Map.of("updated", updated));
    }

    /** 通知接口必须登录 */
    private LoginUser requireLogin() {
        LoginUser user = CurrentUser.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
