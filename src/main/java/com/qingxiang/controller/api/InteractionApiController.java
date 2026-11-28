package com.qingxiang.controller.api;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.Result;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.InteractionService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.FavoriteStateVO;
import com.qingxiang.vo.LikeStateVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 点赞 / 收藏 / 我的收藏。
 * 写请求由 ApiWriteAuthInterceptor 先拦 401；这里再显式校验一次登录。
 */
@RestController
@RequestMapping("/api/v1")
public class InteractionApiController {

    private final InteractionService interactionService;

    /** 注入互动业务层 */
    public InteractionApiController(InteractionService interactionService) {
        this.interactionService = interactionService;
    }

    /** 点赞 */
    @PutMapping("/articles/{id}/like")
    public Result<LikeStateVO> like(@PathVariable Long id) {
        return Result.ok(interactionService.like(id, requireLogin()));
    }

    /** 取消点赞 */
    @DeleteMapping("/articles/{id}/like")
    public Result<LikeStateVO> unlike(@PathVariable Long id) {
        return Result.ok(interactionService.unlike(id, requireLogin()));
    }

    /** 收藏 */
    @PutMapping("/articles/{id}/favorite")
    public Result<FavoriteStateVO> favorite(@PathVariable Long id) {
        return Result.ok(interactionService.favorite(id, requireLogin()));
    }

    /** 取消收藏 */
    @DeleteMapping("/articles/{id}/favorite")
    public Result<FavoriteStateVO> unfavorite(@PathVariable Long id) {
        return Result.ok(interactionService.unfavorite(id, requireLogin()));
    }

    /** 我的收藏分页 */
    @GetMapping("/me/favorites")
    public Result<PageResult<ArticleCardVO>> favorites(
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.ok(interactionService.favorites(requireLogin().getId(), page, size));
    }

    /** 显式登录校验：未登录 401，不依赖前端是否隐藏按钮 */
    private LoginUser requireLogin() {
        LoginUser user = CurrentUser.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
