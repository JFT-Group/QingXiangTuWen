package com.qingxiang.service;

import com.qingxiang.mapper.ArticleCountMapper;
import com.qingxiang.vo.ArticleCountVO;
import org.springframework.stereotype.Service;

/**
 * article 计数列的原子更新。C 模块负责写，B/A 只读。
 */
@Service
public class ArticleCountService {

    private final ArticleCountMapper articleCountMapper;

    /** 注入计数 Mapper */
    public ArticleCountService(ArticleCountMapper articleCountMapper) {
        this.articleCountMapper = articleCountMapper;
    }

    /** 点赞 +1，返回最新计数 */
    public ArticleCountVO increaseLike(Long articleId) {
        articleCountMapper.increaseLike(articleId);
        return counts(articleId);
    }

    /** 点赞 -1，最小为 0，返回最新计数 */
    public ArticleCountVO decreaseLike(Long articleId) {
        articleCountMapper.decreaseLike(articleId);
        return counts(articleId);
    }

    /** 收藏 +1，返回最新计数 */
    public ArticleCountVO increaseFavorite(Long articleId) {
        articleCountMapper.increaseFavorite(articleId);
        return counts(articleId);
    }

    /** 收藏 -1，最小为 0，返回最新计数 */
    public ArticleCountVO decreaseFavorite(Long articleId) {
        articleCountMapper.decreaseFavorite(articleId);
        return counts(articleId);
    }

    /** 读取当前计数；文章不存在时返回 0 / 0 */
    public ArticleCountVO counts(Long articleId) {
        ArticleCountVO counts = articleCountMapper.selectCounts(articleId);
        if (counts == null) {
            return new ArticleCountVO(0, 0);
        }
        if (counts.getLikeCount() == null) {
            counts.setLikeCount(0);
        }
        if (counts.getFavoriteCount() == null) {
            counts.setFavoriteCount(0);
        }
        return counts;
    }
}
