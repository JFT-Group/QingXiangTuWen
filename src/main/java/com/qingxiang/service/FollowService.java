package com.qingxiang.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.entity.SysUser;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.UserFollowMapper;
import com.qingxiang.util.PageUtil;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.FollowStateVO;
import com.qingxiang.vo.UserProfileVO;
import com.qingxiang.vo.UserSummaryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 关注业务层：关注 / 取关、粉丝与关注列表、作者主页、关注流、通知与计数。
 */
@Service
public class FollowService {

    private final UserFollowMapper userFollowMapper;
    private final UserService userService;
    private final ArticleQueryService articleQueryService;
    private final NotificationService notificationService;

    /** 注入关注 Mapper、账号服务、文章查询与通知 */
    public FollowService(UserFollowMapper userFollowMapper,
                         UserService userService,
                         ArticleQueryService articleQueryService,
                         NotificationService notificationService) {
        this.userFollowMapper = userFollowMapper;
        this.userService = userService;
        this.articleQueryService = articleQueryService;
        this.notificationService = notificationService;
    }

    /**
     * 关注目标用户：不能关注自己；重复关注幂等；成功后更新双方计数并通知。
     */
    @Transactional(rollbackFor = Exception.class)
    public FollowStateVO follow(Long targetId, LoginUser user) {
        SysUser target = requireTarget(targetId);
        if (Objects.equals(targetId, user.getId())) {
            throw new BusinessException(400, "不能关注自己");
        }
        int inserted = userFollowMapper.insertIgnore(user.getId(), targetId);
        if (inserted > 0) {
            userFollowMapper.increaseFollowingCount(user.getId());
            userFollowMapper.increaseFollowerCount(targetId);
            notificationService.notify(targetId, user.getId(), "FOLLOW", "USER", targetId,
                    user.getNickname() + " 关注了你");
        }
        return state(targetId, user.getId());
    }

    /**
     * 取关：幂等；只有真正删除关系才回退计数。
     */
    @Transactional(rollbackFor = Exception.class)
    public FollowStateVO unfollow(Long targetId, LoginUser user) {
        requireTarget(targetId);
        int deleted = userFollowMapper.deleteByFollowerAndFollowee(user.getId(), targetId);
        if (deleted > 0) {
            userFollowMapper.decreaseFollowingCount(user.getId());
            userFollowMapper.decreaseFollowerCount(targetId);
        }
        return state(targetId, user.getId());
    }

    /**
     * 粉丝列表：viewerId 为空时 followed 为 false。
     */
    public PageResult<UserSummaryVO> followers(Long userId, Integer page, Integer size, Long viewerId) {
        requireTarget(userId);
        Page<UserSummaryVO> pageObj = new Page<>(PageUtil.page(page), PageUtil.size(size));
        userFollowMapper.selectFollowers(pageObj, userId, viewerId);
        return PageResult.of(pageObj);
    }

    /**
     * 关注列表。
     */
    public PageResult<UserSummaryVO> following(Long userId, Integer page, Integer size, Long viewerId) {
        requireTarget(userId);
        Page<UserSummaryVO> pageObj = new Page<>(PageUtil.page(page), PageUtil.size(size));
        userFollowMapper.selectFollowing(pageObj, userId, viewerId);
        return PageResult.of(pageObj);
    }

    /**
     * 作者主页：用户信息 + 已发布文章数 + 是否已关注。
     */
    public UserProfileVO profile(Long userId, Long viewerId) {
        requireTarget(userId);
        UserProfileVO profile = userFollowMapper.selectProfile(userId, viewerId);
        if (profile == null) {
            throw new BusinessException(404, "用户不存在或已停用");
        }
        profile.setArticleCount(articleQueryService.publishedByAuthor(userId, 1, 1).getTotal());
        return profile;
    }

    /**
     * 作者已发布文章。
     */
    public PageResult<ArticleCardVO> authorArticles(Long userId, Integer page, Integer size) {
        requireTarget(userId);
        return articleQueryService.publishedByAuthor(userId, PageUtil.page(page), PageUtil.size(size));
    }

    /**
     * 关注流：先查关注的作者 id，再交给 B 批量查已发布文章。
     */
    public PageResult<ArticleCardVO> followingFeed(LoginUser user, Integer page, Integer size, String sort) {
        List<Long> authorIds = userFollowMapper.selectFollowingIds(user.getId());
        if (authorIds.isEmpty()) {
            return PageResult.empty(PageUtil.page(page), PageUtil.size(size));
        }
        return articleQueryService.feedByAuthors(authorIds, PageUtil.page(page), PageUtil.size(size), sort);
    }

    /** 目标用户必须存在、未删除、未停用 */
    private SysUser requireTarget(Long targetId) {
        if (targetId == null) {
            throw new BusinessException(404, "用户不存在或已停用");
        }
        SysUser target = userService.findById(targetId);
        if (target == null || !Integer.valueOf(1).equals(target.getStatus())) {
            throw new BusinessException(404, "用户不存在或已停用");
        }
        return target;
    }

    /** 关注状态：从主页查询 followed 与粉丝数 */
    private FollowStateVO state(Long targetId, Long viewerId) {
        UserProfileVO profile = userFollowMapper.selectProfile(targetId, viewerId);
        if (profile == null) {
            throw new BusinessException(404, "用户不存在或已停用");
        }
        return new FollowStateVO(profile.getFollowed(), profile.getFollowerCount());
    }
}
