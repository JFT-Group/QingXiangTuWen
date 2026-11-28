package com.qingxiang.vo;

import lombok.Data;

/**
 * 作者主页：用户信息 + 文章数 + 当前访问者关注状态。
 */
@Data
public class UserProfileVO {

    /** 用户 id */
    private Long id;

    /** 昵称 */
    private String nickname;

    /** 头像 */
    private String avatarUrl;

    /** 简介 */
    private String bio;

    /** 粉丝数 */
    private Integer followerCount;

    /** 关注数 */
    private Integer followingCount;

    /** 已发布文章数 */
    private Long articleCount;

    /** 当前访问者是否已关注 */
    private Boolean followed;
}
