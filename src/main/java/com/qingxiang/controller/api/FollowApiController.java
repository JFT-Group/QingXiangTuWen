package com.qingxiang.controller.api;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.Result;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.FollowService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.FollowStateVO;
import com.qingxiang.vo.UserProfileVO;
import com.qingxiang.vo.UserSummaryVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 关注 API：关注 / 取关、粉丝与关注列表、作者主页、作者文章、关注流。
 */
@RestController
@RequestMapping("/api/v1")
public class FollowApiController {

    private final FollowService followService;

    /** 注入关注业务层 */
    public FollowApiController(FollowService followService) {
        this.followService = followService;
    }

    /** 关注用户 */
    @PutMapping("/users/{id}/follow")
    public Result<FollowStateVO> follow(@PathVariable Long id) {
        return Result.ok(followService.follow(id, requireLogin()));
    }

    /** 取关 */
    @DeleteMapping("/users/{id}/follow")
    public Result<FollowStateVO> unfollow(@PathVariable Long id) {
        return Result.ok(followService.unfollow(id, requireLogin()));
    }

    /** 粉丝列表 */
    @GetMapping("/users/{id}/followers")
    public Result<PageResult<UserSummaryVO>> followers(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.ok(followService.followers(id, page, size, viewerId()));
    }

    /** 关注列表 */
    @GetMapping("/users/{id}/following")
    public Result<PageResult<UserSummaryVO>> following(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.ok(followService.following(id, page, size, viewerId()));
    }

    /** 作者主页 */
    @GetMapping("/users/{id}")
    public Result<UserProfileVO> profile(@PathVariable Long id) {
        return Result.ok(followService.profile(id, viewerId()));
    }

    /** 作者已发布文章 */
    @GetMapping("/users/{id}/articles")
    public Result<PageResult<ArticleCardVO>> articles(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.ok(followService.authorArticles(id, page, size));
    }

    /** 关注流：路径在 articles 下，必须显式登录校验 */
    @GetMapping("/articles/following")
    public Result<PageResult<ArticleCardVO>> followingFeed(
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.ok(followService.followingFeed(requireLogin(), page, size, sort));
    }

    /** 当前登录用户 id；未登录返回 null */
    private Long viewerId() {
        LoginUser user = CurrentUser.get();
        return user == null ? null : user.getId();
    }

    /** 关注 / 取关必须登录 */
    private LoginUser requireLogin() {
        LoginUser user = CurrentUser.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
