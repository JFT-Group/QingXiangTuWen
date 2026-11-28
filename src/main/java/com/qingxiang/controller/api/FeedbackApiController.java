package com.qingxiang.controller.api;

import com.qingxiang.dto.FeedbackRequest;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.Result;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.FeedbackService;
import com.qingxiang.util.CurrentUser;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 减少推荐 API：只影响当前账号。
 */
@RestController
@RequestMapping("/api/v1")
public class FeedbackApiController {

    private final FeedbackService feedbackService;

    /** 注入减少推荐业务层 */
    public FeedbackApiController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    /** 减少推荐 */
    @PostMapping("/feedback")
    public Result<Void> add(@Valid @RequestBody FeedbackRequest request) {
        feedbackService.add(requireLogin(), request.getArticleId());
        return Result.ok();
    }

    /** 取消减少推荐 */
    @DeleteMapping("/feedback/{articleId}")
    public Result<Void> remove(@PathVariable Long articleId) {
        feedbackService.remove(requireLogin(), articleId);
        return Result.ok();
    }

    /** 显式登录校验 */
    private LoginUser requireLogin() {
        LoginUser user = CurrentUser.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
