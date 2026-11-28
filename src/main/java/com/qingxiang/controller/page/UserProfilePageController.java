package com.qingxiang.controller.page;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.service.FollowService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.UserProfileVO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;

/**
 * 作者主页：资料、作品、粉丝/关注 Tab。
 */
@Controller
public class UserProfilePageController {

    private final FollowService followService;

    /** 注入关注业务层 */
    public UserProfilePageController(FollowService followService) {
        this.followService = followService;
    }

    /**
     * 作者主页；tab 支持从账号中心直达粉丝（followers）或关注（following）列表。
     */
    @GetMapping("/users/{id}")
    public String profile(@PathVariable Long id,
                          @RequestParam(defaultValue = "articles") String tab,
                          HttpServletRequest request, Model model) {
        LoginUser viewer = CurrentUser.get();
        Long viewerId = viewer == null ? null : viewer.getId();
        UserProfileVO profile = followService.profile(id, viewerId);
        PageResult<ArticleCardVO> articles = followService.authorArticles(id, 1, 24);
        model.addAttribute("profile", profile);
        model.addAttribute("articles", articles);
        model.addAttribute("tab", normalizeTab(tab));
        model.addAttribute("self", viewerId != null && viewerId.equals(id));
        model.addAttribute("active", "discover");
        PageSupport.common(model, request);
        return "user-profile";
    }

    /** 只接受三个已知分区，其余回落到作品 */
    private String normalizeTab(String tab) {
        if ("followers".equals(tab) || "following".equals(tab)) {
            return tab;
        }
        return "articles";
    }
}
