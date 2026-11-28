package com.qingxiang.service;

import com.qingxiang.dto.ArticleQuery;
import com.qingxiang.dto.PageResult;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.ArticleDetailVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * C 模块的只读入口。单独实现接口，避免 ArticleService 被 JDK 动态代理后
 * 无法按具体类型注入（A 的 @EnableAspectJAutoProxy 默认 JDK 代理）。
 */
@Service
public class ArticleQueryServiceImpl implements ArticleQueryService {

    private final ArticleService articleService;

    public ArticleQueryServiceImpl(ArticleService articleService) {
        this.articleService = articleService;
    }

    @Override
    public PageResult<ArticleCardVO> feed(ArticleQuery query) {
        return articleService.feed(query);
    }

    /** C 关注流：按作者 id 查已发布文章 */
    @Override
    public PageResult<ArticleCardVO> feedByAuthors(List<Long> authorIds, int page, int size, String sort) {
        return articleService.feedByAuthors(authorIds, page, size, sort);
    }

    @Override
    public ArticleDetailVO publishedDetail(Long id) {
        return articleService.publishedDetail(id);
    }

    @Override
    public PageResult<ArticleCardVO> publishedByAuthor(Long authorId, int page, int size) {
        return articleService.publishedByAuthor(authorId, page, size);
    }

    /** C 我的收藏：按 id 批量取已发布卡片 */
    @Override
    public List<ArticleCardVO> cardsByIds(List<Long> ids) {
        return articleService.cardsByIds(ids);
    }

    /** C 删除评论时校验文章作者 */
    @Override
    public Long authorIdOf(Long articleId) {
        return articleService.authorIdOf(articleId);
    }

    @Override
    public boolean isPublished(Long id) {
        return articleService.isPublished(id);
    }
}
