package com.qingxiang.controller.page;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.PageResult;
import com.qingxiang.service.CommentService;
import com.qingxiang.vo.AdminCommentVO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpServletRequest;

/**
 * 评论治理页面。
 */
@Controller
public class AdminCommentPageController {

    private final CommentService commentService;

    /** 注入评论业务层 */
    public AdminCommentPageController(CommentService commentService) {
        this.commentService = commentService;
    }

    /** 评论治理列表 */
    @GetMapping("/admin/comments")
    @RequirePermission("comment:manage")
    public String comments(HttpServletRequest request, Model model) {
        PageResult<AdminCommentVO> comments = commentService.adminList(null, null, null, 1, 20);
        model.addAttribute("comments", comments);
        model.addAttribute("active", "comments");
        PageSupport.common(model, request);
        return "admin-comments";
    }
}
