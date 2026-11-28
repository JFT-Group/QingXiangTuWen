package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qingxiang.entity.ArticleFavorite;
import org.apache.ibatis.annotations.Param;

/**
 * 收藏关系。幂等插入与删除返回影响行数，Service 据此决定是否更新计数。
 */
public interface ArticleFavoriteMapper extends BaseMapper<ArticleFavorite> {

    /**
     * 幂等插入收藏关系。
     *
     * @return 1 表示新插入，0 表示已收藏
     */
    int insertIgnore(@Param("userId") Long userId, @Param("articleId") Long articleId);

    /**
     * 取消收藏。
     *
     * @return 实际删除行数
     */
    int deleteByUserAndArticle(@Param("userId") Long userId, @Param("articleId") Long articleId);

    /**
     * 查询当前用户是否已收藏。
     *
     * @return 0 未收藏 / 1 已收藏
     */
    int countByUserAndArticle(@Param("userId") Long userId, @Param("articleId") Long articleId);
}
