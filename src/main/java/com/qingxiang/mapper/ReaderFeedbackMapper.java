package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qingxiang.entity.ReaderFeedback;
import org.apache.ibatis.annotations.Param;

/**
 * 减少推荐数据访问。
 */
public interface ReaderFeedbackMapper extends BaseMapper<ReaderFeedback> {

    /** 减少推荐；已存在返回 0 */
    int insertIgnore(@Param("userId") Long userId, @Param("articleId") Long articleId);

    /** 取消减少推荐；不存在返回 0 */
    int deleteByUserAndArticle(@Param("userId") Long userId, @Param("articleId") Long articleId);

    /** 是否已减少推荐 */
    int countByUserAndArticle(@Param("userId") Long userId, @Param("articleId") Long articleId);
}
