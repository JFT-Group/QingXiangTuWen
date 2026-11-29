package com.qingxiang.service;

import com.qingxiang.mapper.ArticleFavoriteMapper;
import com.qingxiang.mapper.ArticleLikeMapper;
import com.qingxiang.mapper.UserFollowMapper;
import com.qingxiang.vo.ArticleDetailVO;
import org.springframework.stereotype.Service;

/**
 * 详情互动状态只读回填：liked / favorited / followedAuthor。
 */
@Service
public class InteractionQueryServiceImpl implements InteractionQueryService {

    private final ArticleLikeMapper articleLikeMapper;
    private final ArticleFavoriteMapper articleFavoriteMapper;
    private final UserFollowMapper userFollowMapper;

    /** 注入点赞 / 收藏 / 关注 Mapper，不依赖 ArticleService，避免循环依赖 */
    public InteractionQueryServiceImpl(ArticleLikeMapper articleLikeMapper,
                                       ArticleFavoriteMapper articleFavoriteMapper,
                                       UserFollowMapper userFollowMapper) {
        this.articleLikeMapper = articleLikeMapper;
        this.articleFavoriteMapper = articleFavoriteMapper;
        this.userFollowMapper = userFollowMapper;
    }

    /** 查关系表，把 liked / favorited / followedAuthor 写回详情 VO */
    @Override
    public void fillState(ArticleDetailVO detail, Long viewerId) {
        if (detail == null || detail.getId() == null || viewerId == null) {
            return;
        }
        detail.setLiked(articleLikeMapper.countByUserAndArticle(viewerId, detail.getId()) > 0);
        detail.setFavorited(articleFavoriteMapper.countByUserAndArticle(viewerId, detail.getId()) > 0);
        Long authorId = detail.getAuthorId();
        detail.setFollowedAuthor(authorId != null
                && !authorId.equals(viewerId)
                && userFollowMapper.countByFollowerAndFollowee(viewerId, authorId) > 0);
    }
}
