package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.entity.SysUser;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.UserFollowMapper;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.FollowStateVO;
import com.qingxiang.vo.UserProfileVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 关注业务层单元测试：自己、目标不存在、幂等、计数、通知、关注流。
 */
class FollowServiceTest {

    private UserFollowMapper userFollowMapper;
    private UserService userService;
    private ArticleQueryService articleQueryService;
    private NotificationService notificationService;
    private FollowService service;

    private final LoginUser reader = new LoginUser(3L, "reader", "阅读者小图", 1L, "READER", 0, Set.of());

    @BeforeEach
    void setUp() {
        userFollowMapper = mock(UserFollowMapper.class);
        userService = mock(UserService.class);
        articleQueryService = mock(ArticleQueryService.class);
        notificationService = mock(NotificationService.class);
        service = new FollowService(userFollowMapper, userService, articleQueryService, notificationService);
        when(userService.findById(2L)).thenReturn(user(2L, "创作者小享"));
        when(userService.findById(3L)).thenReturn(user(3L, "阅读者小图"));
    }

    /** 不能关注自己 */
    @Test
    void cannotFollowSelf() {
        assertThrows(BusinessException.class, () -> service.follow(3L, reader));
        verify(userFollowMapper, never()).insertIgnore(anyLong(), anyLong());
    }

    /** 目标用户不存在 404 */
    @Test
    void targetNotFound() {
        assertThrows(BusinessException.class, () -> service.follow(99L, reader));
        verify(userFollowMapper, never()).insertIgnore(anyLong(), anyLong());
    }

    /** 首次关注：更新双方计数并通知 */
    @Test
    void followUpdatesCountsAndNotifies() {
        when(userFollowMapper.insertIgnore(3L, 2L)).thenReturn(1);
        when(userFollowMapper.selectProfile(2L, 3L)).thenReturn(profile(5, true));

        FollowStateVO state = service.follow(2L, reader);

        assertTrue(state.getFollowed());
        assertEquals(5, state.getFollowerCount());
        verify(userFollowMapper).increaseFollowingCount(3L);
        verify(userFollowMapper).increaseFollowerCount(2L);
        verify(notificationService).notify(eq(2L), eq(3L), eq("FOLLOW"), eq("USER"), eq(2L),
                contains("关注了你"));
    }

    /** 重复关注：计数和通知都不重复 */
    @Test
    void duplicateFollowIsIdempotent() {
        when(userFollowMapper.insertIgnore(3L, 2L)).thenReturn(0);
        when(userFollowMapper.selectProfile(2L, 3L)).thenReturn(profile(5, true));

        FollowStateVO state = service.follow(2L, reader);

        assertTrue(state.getFollowed());
        verify(userFollowMapper, never()).increaseFollowingCount(anyLong());
        verify(userFollowMapper, never()).increaseFollowerCount(anyLong());
        verify(notificationService, never()).notify(anyLong(), anyLong(), anyString(), anyString(), anyLong(), anyString());
    }

    /** 取关：计数回退 */
    @Test
    void unfollowUpdatesCounts() {
        when(userFollowMapper.deleteByFollowerAndFollowee(3L, 2L)).thenReturn(1);
        when(userFollowMapper.selectProfile(2L, 3L)).thenReturn(profile(4, false));

        FollowStateVO state = service.unfollow(2L, reader);

        assertFalse(state.getFollowed());
        assertEquals(4, state.getFollowerCount());
        verify(userFollowMapper).decreaseFollowingCount(3L);
        verify(userFollowMapper).decreaseFollowerCount(2L);
    }

    /** 没有关注任何人时关注流为空 */
    @Test
    void followingFeedEmptyWhenNoFollow() {
        when(userFollowMapper.selectFollowingIds(3L)).thenReturn(List.of());

        PageResult<ArticleCardVO> result = service.followingFeed(reader, 1, 10, "latest");

        assertEquals(0, result.getTotal());
        assertTrue(result.getList().isEmpty());
    }

    /** 有关注时交给 B 的 feedByAuthors */
    @Test
    void followingFeedDelegatesToArticleQuery() {
        when(userFollowMapper.selectFollowingIds(3L)).thenReturn(List.of(2L, 4L));
        PageResult<ArticleCardVO> expected = PageResult.of(List.of(new ArticleCardVO()), 1, 1, 10);
        when(articleQueryService.feedByAuthors(List.of(2L, 4L), 1, 10, "latest")).thenReturn(expected);

        PageResult<ArticleCardVO> result = service.followingFeed(reader, 1, 10, "latest");

        assertEquals(1, result.getTotal());
        verify(articleQueryService).feedByAuthors(List.of(2L, 4L), 1, 10, "latest");
    }

    /** 作者主页补文章数 */
    @Test
    void profileFillsArticleCount() {
        when(userFollowMapper.selectProfile(2L, 3L)).thenReturn(profile(5, true));
        when(articleQueryService.publishedByAuthor(2L, 1, 1))
                .thenReturn(PageResult.of(List.of(), 7, 1, 1));

        UserProfileVO profile = service.profile(2L, 3L);

        assertNotNull(profile);
        assertEquals(7L, profile.getArticleCount());
    }

    private SysUser user(Long id, String nickname) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setNickname(nickname);
        user.setStatus(1);
        return user;
    }

    private UserProfileVO profile(int followerCount, boolean followed) {
        UserProfileVO profile = new UserProfileVO();
        profile.setId(2L);
        profile.setFollowerCount(followerCount);
        profile.setFollowingCount(1);
        profile.setFollowed(followed);
        return profile;
    }
}
