package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.qingxiang.entity.UserFollow;
import com.qingxiang.vo.UserProfileVO;
import com.qingxiang.vo.UserSummaryVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 关注关系数据访问：幂等关注、粉丝/关注列表、作者主页、计数。
 */
public interface UserFollowMapper extends BaseMapper<UserFollow> {

    /** 关注；已存在返回 0 */
    int insertIgnore(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    /** 取关；不存在返回 0 */
    int deleteByFollowerAndFollowee(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    /** 是否已关注 */
    int countByFollowerAndFollowee(@Param("followerId") Long followerId, @Param("followeeId") Long followeeId);

    /** 当前用户关注的所有作者 id */
    List<Long> selectFollowingIds(@Param("followerId") Long followerId);

    /** 关注数 +1 */
    int increaseFollowingCount(@Param("userId") Long userId);

    /** 关注数 -1，最小为 0 */
    int decreaseFollowingCount(@Param("userId") Long userId);

    /** 粉丝数 +1 */
    int increaseFollowerCount(@Param("userId") Long userId);

    /** 粉丝数 -1，最小为 0 */
    int decreaseFollowerCount(@Param("userId") Long userId);

    /** 粉丝列表；viewerId 为空时 followed 为 false */
    IPage<UserSummaryVO> selectFollowers(IPage<UserSummaryVO> page,
                                         @Param("userId") Long userId,
                                         @Param("viewerId") Long viewerId);

    /** 关注列表 */
    IPage<UserSummaryVO> selectFollowing(IPage<UserSummaryVO> page,
                                         @Param("userId") Long userId,
                                         @Param("viewerId") Long viewerId);

    /** 作者主页 */
    UserProfileVO selectProfile(@Param("userId") Long userId, @Param("viewerId") Long viewerId);
}
