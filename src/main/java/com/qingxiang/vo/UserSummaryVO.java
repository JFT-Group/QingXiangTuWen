package com.qingxiang.vo;

import lombok.Data;

/**
 * 用户摘要：粉丝 / 关注列表项。
 */
@Data
public class UserSummaryVO {

    /** 用户 id */
    private Long id;

    /** 登录名，列表用于区分同名用户 */
    private String username;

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

    /** 当前访问者是否已关注该用户 */
    private Boolean followed;
}
