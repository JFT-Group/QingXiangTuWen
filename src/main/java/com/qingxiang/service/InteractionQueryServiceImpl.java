package com.qingxiang.service;

import com.qingxiang.mapper.ArticleFavoriteMapper;
import com.qingxiang.mapper.ArticleLikeMapper;
import com.qingxiang.vo.ArticleDetailVO;
import org.springframework.stereotype.Service;

/**
 * 详情互动状态只读回填：liked / favorited。
 * followedAuthor 在 P4 接入关注模块后补。
 */
@Service
public class InteractionQueryServiceImpl implements InteractionQueryService {

    private final ArticleLikeMapper articleLikeMapper;
    private final ArticleFavoriteMapper articleFavoriteMapper;

    /** 注入点赞 / 收藏 Mapper，不依赖 ArticleService，避免循环依赖 */
    public InteractionQueryServiceImpl(ArticleLikeMapper articleLikeMapper,
                                       ArticleFavoriteMapper articleFavoriteMapper) {
        this.articleLikeMapper = articleLikeMapper;
        this.articleFavoriteMapper = articleFavoriteMapper;
    }

    /** 查两张关系表，把 liked / favorited 写回详情 VO */
    @Override
    public void fillState(ArticleDetailVO detail, Long viewerId) {
        if (detail == null || detail.getId() == null || viewerId == null) {
            return;
        }
        detail.setLiked(articleLikeMapper.countByUserAndArticle(viewerId, detail.getId()) > 0);
        detail.setFavorited(articleFavoriteMapper.countByUserAndArticle(viewerId, detail.getId()) > 0);
    }
}
