package com.qingxiang.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 点赞 / 收藏计数的原子读取结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArticleCountVO {

    /** 点赞数 */
    private Integer likeCount;

    /** 收藏数 */
    private Integer favoriteCount;
}
