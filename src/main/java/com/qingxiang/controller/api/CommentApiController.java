package com.qingxiang.controller.api;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.CommentCreateRequest;
import com.qingxiang.dto.CommentStatusRequest;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.Result;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.CommentService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.AdminCommentVO;
import com.qingxiang.vo.CommentVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

/**
 * 评论 API：列表、发表、删除、后台治理。
 */
@RestController
@RequestMapping("/api/v1")
public class CommentApiController {

    private final CommentService commentService;

    /** 注入评论业务层 */
    public CommentApiController(CommentService commentService) {
        this.commentService = commentService;
    }

    /** 文章评论列表：一级评论分页 + 回复 */
    @GetMapping("/articles/{id}/comments")
    public Result<PageResult<CommentVO>> list(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.ok(commentService.list(id, page, size));
    }

    /** 发表评论或回复 */
    @PostMapping("/articles/{id}/comments")
    public Result<CommentVO> create(@PathVariable Long id,
                                    @Valid @RequestBody CommentCreateRequest request) {
        return Result.ok(commentService.create(id, requireLogin(), request));
    }

    /** 删除评论：评论作者 / 文章作者 / 审核者 */
    @DeleteMapping("/comments/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(id, requireLogin());
        return Result.ok();
    }

    /** 后台评论治理列表 */
    @GetMapping("/admin/comments")
    @RequirePermission("comment:manage")
    public Result<PageResult<AdminCommentVO>> adminList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long articleId,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.ok(commentService.adminList(keyword, status, articleId, page, size));
    }

    /** 隐藏 / 恢复评论 */
    @PutMapping("/admin/comments/{id}/status")
    @RequirePermission("comment:manage")
    public Result<Map<String, Object>> updateStatus(@PathVariable Long id,
                                                    @Valid @RequestBody CommentStatusRequest request) {
        return Result.ok(commentService.updateStatus(id, requireLogin(), request));
    }

    /** 显式登录校验：未登录 401 */
    private LoginUser requireLogin() {
        LoginUser user = CurrentUser.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
