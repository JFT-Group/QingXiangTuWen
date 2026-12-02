package com.qingxiang.controller.api;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.ArticleQuery;
import com.qingxiang.dto.BatchReviewRequest;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.Result;
import com.qingxiang.dto.ReviewRequest;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.ReviewService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.ArticleDetailVO;
import com.qingxiang.vo.BatchResultVO;
import com.qingxiang.vo.ReviewItemVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewApiController {

    private final ReviewService reviewService;

    public ReviewApiController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    @RequirePermission("article:review")
    public Result<PageResult<ReviewItemVO>> queue(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        ArticleQuery query = new ArticleQuery();
        query.setKeyword(keyword);
        query.setCategoryId(categoryId);
        query.setPage(page == null ? 1 : page);
        query.setSize(size == null ? 10 : size);
        return Result.ok(reviewService.queue(query));
    }

    @GetMapping("/{id}")
    @RequirePermission("article:review")
    public Result<ArticleDetailVO> detail(@PathVariable Long id) {
        return Result.ok(reviewService.detail(id, requireLogin()));
    }

    @PostMapping("/{id}/approve")
    @RequirePermission("article:review")
    public Result<Map<String, Object>> approve(@PathVariable Long id) {
        return Result.ok(reviewService.approve(id, requireLogin()));
    }

    @PostMapping("/{id}/reject")
    @RequirePermission("article:review")
    public Result<Map<String, Object>> reject(@PathVariable Long id,
                                              @Valid @RequestBody ReviewRequest request) {
        return Result.ok(reviewService.reject(id, request.getReason(), requireLogin()));
    }

    @PostMapping("/batch")
    @RequirePermission("article:batch")
    public Result<BatchResultVO> batch(@Valid @RequestBody BatchReviewRequest request) {
        return Result.ok(reviewService.batch(request, requireLogin()));
    }

    private LoginUser requireLogin() {
        LoginUser user = CurrentUser.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
