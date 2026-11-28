package com.qingxiang.service;

import com.qingxiang.dto.ArticleQuery;
import com.qingxiang.dto.PageResult;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.ArticleDetailVO;

import java.util.List;

/**
 * B 向 C 暴露的只读查询契约：C 不直接依赖 B 的 Mapper / 实体。
 */
public interface ArticleQueryService {

    PageResult<ArticleCardVO> feed(ArticleQuery query);

    /** C 关注流：按作者 id 查已发布文章 */
    PageResult<ArticleCardVO> feedByAuthors(List<Long> authorIds, int page, int size, String sort);

    ArticleDetailVO publishedDetail(Long id);

    PageResult<ArticleCardVO> publishedByAuthor(Long authorId, int page, int size);

    /** 按 id 批量取已发布文章卡片；返回顺序不保证，调用方自行排序。 */
    List<ArticleCardVO> cardsByIds(List<Long> ids);

    /** 取文章作者；文章不存在或已删除返回 null。C 删除评论时校验权限。 */
    Long authorIdOf(Long articleId);

    boolean isPublished(Long id);
}
