package com.qingxiang.mapper;

import com.qingxiang.vo.ArticleCountVO;
import org.apache.ibatis.annotations.Param;

/**
 * C 模块维护的 article 计数列：点赞 / 收藏。
 * 只更新计数，不碰文章状态与内容。
 */
public interface ArticleCountMapper {

    /** 点赞数 +1 */
    int increaseLike(@Param("articleId") Long articleId);

    /** 点赞数 -1，最小为 0 */
    int decreaseLike(@Param("articleId") Long articleId);

    /** 收藏数 +1 */
    int increaseFavorite(@Param("articleId") Long articleId);

    /** 收藏数 -1，最小为 0 */
    int decreaseFavorite(@Param("articleId") Long articleId);

    /** 评论数 +1 */
    int increaseComment(@Param("articleId") Long articleId);

    /** 评论数 -1，最小为 0 */
    int decreaseComment(@Param("articleId") Long articleId);

    /** 评论数增加 amount */
    int increaseCommentBy(@Param("articleId") Long articleId, @Param("amount") int amount);

    /** 评论数减少 amount，最小为 0 */
    int decreaseCommentBy(@Param("articleId") Long articleId, @Param("amount") int amount);

    /** 读取评论数；文章不存在返回 null */
    Integer selectCommentCount(@Param("articleId") Long articleId);

    /** 读取当前点赞 / 收藏计数；文章不存在返回 null */
    ArticleCountVO selectCounts(@Param("articleId") Long articleId);
}
