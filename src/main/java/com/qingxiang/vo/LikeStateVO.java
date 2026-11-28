package com.qingxiang.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 点赞接口返回：liked + likeCount。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LikeStateVO {

    /** 当前用户是否已点赞 */
    private Boolean liked;

    /** 最新点赞总数 */
    private Integer likeCount;
}
