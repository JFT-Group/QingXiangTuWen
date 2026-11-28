package com.qingxiang.service;

import com.qingxiang.vo.ArticleDetailVO;

/**
 * B 的详情接口在返回前调用，回填当前用户的互动状态。
 */
public interface InteractionQueryService {

    /**
     * 回填当前用户对文章的互动状态。
     * viewerId 为空时保持默认 false。
     */
    void fillState(ArticleDetailVO detail, Long viewerId);
}
