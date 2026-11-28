package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qingxiang.entity.ArticleLike;
import org.apache.ibatis.annotations.Param;

/**
 * 点赞关系。幂等插入与删除返回影响行数，Service 据此决定是否更新计数。
 */
public interface ArticleLikeMapper extends BaseMapper<ArticleLike> {

    /**
     * 幂等插入点赞关系。
     *
     * @return 1 表示新插入，0 表示已点赞
     */
    int insertIgnore(@Param("userId") Long userId, @Param("articleId") Long articleId);

    /**
     * 取消点赞。
     *
     * @return 实际删除行数
     */
    int deleteByUserAndArticle(@Param("userId") Long userId, @Param("articleId") Long articleId);

    /**
     * 查询当前用户是否已点赞。
     *
     * @return 0 未点赞 / 1 已点赞
     */
    int countByUserAndArticle(@Param("userId") Long userId, @Param("articleId") Long articleId);
}
