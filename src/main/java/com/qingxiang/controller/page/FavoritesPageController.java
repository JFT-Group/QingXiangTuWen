package com.qingxiang.controller.page;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.service.InteractionService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.ArticleCardVO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpServletRequest;

/**
 * 我的收藏页面。
 */
@Controller
public class FavoritesPageController {

    private final InteractionService interactionService;

    /** 注入互动业务层 */
    public FavoritesPageController(InteractionService interactionService) {
        this.interactionService = interactionService;
    }

    /** 我的收藏 */
    @GetMapping("/me/favorites")
    public String favorites(HttpServletRequest request, Model model) {
        LoginUser viewer = CurrentUser.get();
        PageResult<ArticleCardVO> favorites = interactionService.favorites(viewer.getId(), 1, 24);
        model.addAttribute("favorites", favorites);
        model.addAttribute("active", "favorites");
        PageSupport.common(model, request);
        return "favorites";
    }
}
