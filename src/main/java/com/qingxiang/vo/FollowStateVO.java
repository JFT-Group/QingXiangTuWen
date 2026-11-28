package com.qingxiang.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 关注 / 取关后的状态。
 */
@Data
@AllArgsConstructor
public class FollowStateVO {

    /** 当前访问者是否已关注目标用户 */
    private Boolean followed;

    /** 目标用户粉丝数 */
    private Integer followerCount;
}
