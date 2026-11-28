package com.qingxiang.controller.page;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.service.FollowService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.ArticleCardVO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpServletRequest;

/**
 * 关注流页面。
 */
@Controller
public class FollowingPageController {

    private final FollowService followService;

    /** 注入关注业务层 */
    public FollowingPageController(FollowService followService) {
        this.followService = followService;
    }

    /** 当前用户关注流 */
    @GetMapping("/following")
    public String following(HttpServletRequest request, Model model) {
        LoginUser viewer = CurrentUser.get();
        PageResult<ArticleCardVO> articles = followService.followingFeed(viewer, 1, 24, "latest");
        model.addAttribute("articles", articles);
        model.addAttribute("active", "following");
        PageSupport.common(model, request);
        return "following";
    }
}
