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

    /** 评论 +1，返回最新评论数 */
    public Integer increaseComment(Long articleId) {
        articleCountMapper.increaseComment(articleId);
        return commentCount(articleId);
    }

    /** 评论 -1，最小为 0，返回最新评论数 */
    public Integer decreaseComment(Long articleId) {
        articleCountMapper.decreaseComment(articleId);
        return commentCount(articleId);
    }

    /** 评论增加 amount，返回最新评论数 */
    public Integer increaseCommentBy(Long articleId, int amount) {
        if (amount > 0) {
            articleCountMapper.increaseCommentBy(articleId, amount);
        }
        return commentCount(articleId);
    }

    /** 评论减少 amount，最小为 0，返回最新评论数 */
    public Integer decreaseCommentBy(Long articleId, int amount) {
        if (amount > 0) {
            articleCountMapper.decreaseCommentBy(articleId, amount);
        }
        return commentCount(articleId);
    }

    /** 读取评论数；文章不存在返回 0 */
    public Integer commentCount(Long articleId) {
        Integer count = articleCountMapper.selectCommentCount(articleId);
        return count == null ? 0 : count;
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
