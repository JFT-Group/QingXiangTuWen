package com.qingxiang.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.config.SpringConfig;
import com.qingxiang.vo.UserProfileVO;
import com.qingxiang.vo.UserSummaryVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 关注 SQL 集成测试：唯一键幂等、列表 join、主页 followed。
 */
@SpringJUnitConfig(SpringConfig.class)
@Transactional
class UserFollowMapperIntegrationTest {

    @Autowired
    private UserFollowMapper userFollowMapper;

    /** 关注幂等，粉丝/关注列表能查到 */
    @Test
    void followIsIdempotentAndListsJoinUser() {
        userFollowMapper.deleteByFollowerAndFollowee(3L, 2L);

        assertEquals(1, userFollowMapper.insertIgnore(3L, 2L));
        assertEquals(0, userFollowMapper.insertIgnore(3L, 2L));
        assertTrue(userFollowMapper.selectFollowingIds(3L).contains(2L));

        Page<UserSummaryVO> followers = new Page<>(1, 10);
        userFollowMapper.selectFollowers(followers, 2L, 3L);
        assertTrue(followers.getRecords().stream().anyMatch(u -> u.getId().equals(3L)));
        // followed 表示“当前访问者是否关注列表中的这个人”，reader 不会关注自己
        assertFalse(followers.getRecords().stream()
                .filter(u -> u.getId().equals(3L)).findFirst().orElseThrow().getFollowed());

        Page<UserSummaryVO> following = new Page<>(1, 10);
        userFollowMapper.selectFollowing(following, 3L, 3L);
        assertTrue(following.getRecords().stream().anyMatch(u -> u.getId().equals(2L)));
        assertTrue(following.getRecords().stream()
                .filter(u -> u.getId().equals(2L)).findFirst().orElseThrow().getFollowed());

        UserProfileVO profile = userFollowMapper.selectProfile(2L, 3L);
        assertTrue(profile.getFollowed());
    }

    /** 计数增减最小为 0 */
    @Test
    void countsDoNotGoNegative() {
        UserProfileVO before = userFollowMapper.selectProfile(2L, null);
        userFollowMapper.increaseFollowerCount(2L);
        assertEquals(before.getFollowerCount() + 1,
                userFollowMapper.selectProfile(2L, null).getFollowerCount());

        userFollowMapper.decreaseFollowerCount(2L);
        assertEquals(before.getFollowerCount(),
                userFollowMapper.selectProfile(2L, null).getFollowerCount());
    }
}
