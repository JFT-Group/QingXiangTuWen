package com.qingxiang.controller.api;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.Result;
import com.qingxiang.dto.ReviewRequest;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.ReviewService;
import com.qingxiang.util.CurrentUser;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/articles")
public class AdminArticleApiController {

    private final ReviewService reviewService;

    public AdminArticleApiController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/{id}/unpublish")
    @RequirePermission("article:unpublish")
    public Result<Map<String, Object>> unpublish(@PathVariable Long id,
                                                 @Valid @RequestBody ReviewRequest request) {
        return Result.ok(reviewService.unpublish(id, request.getReason(), requireLogin()));
    }

    @PostMapping("/{id}/republish")
    @RequirePermission("article:unpublish")
    public Result<Map<String, Object>> republish(@PathVariable Long id) {
        return Result.ok(reviewService.republish(id, requireLogin()));
    }

    private LoginUser requireLogin() {
        LoginUser user = CurrentUser.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
