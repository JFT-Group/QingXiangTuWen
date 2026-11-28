package com.qingxiang.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收藏接口返回：favorited + favoriteCount。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteStateVO {

    /** 当前用户是否已收藏 */
    private Boolean favorited;

    /** 最新收藏总数 */
    private Integer favoriteCount;
}
