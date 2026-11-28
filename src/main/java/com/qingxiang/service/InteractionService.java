package com.qingxiang.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.entity.ArticleFavorite;
import com.qingxiang.mapper.ArticleFavoriteMapper;
import com.qingxiang.mapper.ArticleLikeMapper;
import com.qingxiang.util.PageUtil;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.ArticleCountVO;
import com.qingxiang.vo.ArticleDetailVO;
import com.qingxiang.vo.FavoriteStateVO;
import com.qingxiang.vo.LikeStateVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 点赞 / 收藏业务层。
 * 固定流程：校验文章已发布 → 关系表幂等写入 → 同事务更新计数 → 通知作者。
 */
@Service
public class InteractionService {

    private final ArticleLikeMapper articleLikeMapper;
    private final ArticleFavoriteMapper articleFavoriteMapper;
    private final ArticleCountService articleCountService;
    private final ArticleQueryService articleQueryService;
    private final NotificationService notificationService;

    /** 注入点赞 / 收藏 / 计数 / 文章查询 / 通知 */
    public InteractionService(ArticleLikeMapper articleLikeMapper,
                              ArticleFavoriteMapper articleFavoriteMapper,
                              ArticleCountService articleCountService,
                              ArticleQueryService articleQueryService,
                              NotificationService notificationService) {
        this.articleLikeMapper = articleLikeMapper;
        this.articleFavoriteMapper = articleFavoriteMapper;
        this.articleCountService = articleCountService;
        this.articleQueryService = articleQueryService;
        this.notificationService = notificationService;
    }

    /** 点赞：已发布校验、幂等插入、计数 +1、通知作者 */
    @Transactional(rollbackFor = Exception.class)
    public LikeStateVO like(Long articleId, LoginUser user) {
        ArticleDetailVO article = articleQueryService.publishedDetail(articleId);
        int inserted = articleLikeMapper.insertIgnore(user.getId(), articleId);
        ArticleCountVO counts = inserted == 1
                ? articleCountService.increaseLike(articleId)
                : articleCountService.counts(articleId);
        if (inserted == 1) {
            notifyAuthor(article, user, "LIKE", "赞了你的");
        }
        return new LikeStateVO(true, counts.getLikeCount());
    }

    /** 取消点赞：删除关系成功才回退计数 */
    @Transactional(rollbackFor = Exception.class)
    public LikeStateVO unlike(Long articleId, LoginUser user) {
        articleQueryService.publishedDetail(articleId);
        int deleted = articleLikeMapper.deleteByUserAndArticle(user.getId(), articleId);
        ArticleCountVO counts = deleted == 1
                ? articleCountService.decreaseLike(articleId)
                : articleCountService.counts(articleId);
        return new LikeStateVO(false, counts.getLikeCount());
    }

    /** 收藏：已发布校验、幂等插入、计数 +1、通知作者 */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteStateVO favorite(Long articleId, LoginUser user) {
        ArticleDetailVO article = articleQueryService.publishedDetail(articleId);
        int inserted = articleFavoriteMapper.insertIgnore(user.getId(), articleId);
        ArticleCountVO counts = inserted == 1
                ? articleCountService.increaseFavorite(articleId)
                : articleCountService.counts(articleId);
        if (inserted == 1) {
            notifyAuthor(article, user, "FAVORITE", "收藏了你的");
        }
        return new FavoriteStateVO(true, counts.getFavoriteCount());
    }

    /** 取消收藏：删除关系成功才回退计数 */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteStateVO unfavorite(Long articleId, LoginUser user) {
        articleQueryService.publishedDetail(articleId);
        int deleted = articleFavoriteMapper.deleteByUserAndArticle(user.getId(), articleId);
        ArticleCountVO counts = deleted == 1
                ? articleCountService.decreaseFavorite(articleId)
                : articleCountService.counts(articleId);
        return new FavoriteStateVO(false, counts.getFavoriteCount());
    }

    /** 我的收藏：先分页查关系，再按关系顺序组装文章卡片。 */
    public PageResult<ArticleCardVO> favorites(Long userId, Integer page, Integer size) {
        int safePage = PageUtil.page(page);
        int safeSize = PageUtil.size(size);
        Page<ArticleFavorite> relationPage = new Page<>(safePage, safeSize);
        articleFavoriteMapper.selectPage(relationPage, Wrappers.<ArticleFavorite>lambdaQuery()
                .eq(ArticleFavorite::getUserId, userId)
                .orderByDesc(ArticleFavorite::getCreateTime)
                .orderByDesc(ArticleFavorite::getId));

        List<Long> articleIds = relationPage.getRecords().stream()
                .map(ArticleFavorite::getArticleId)
                .toList();
        if (articleIds.isEmpty()) {
            return PageResult.empty(safePage, safeSize);
        }
        Map<Long, ArticleCardVO> cardMap = articleQueryService.cardsByIds(articleIds).stream()
                .collect(Collectors.toMap(ArticleCardVO::getId, Function.identity(), (left, right) -> left));
        List<ArticleCardVO> list = articleIds.stream()
                .map(cardMap::get)
                .filter(Objects::nonNull)
                .toList();
        return PageResult.of(list, relationPage.getTotal(), safePage, safeSize);
    }

    /** 通知作者；作者为空或自己操作自己时跳过 */
    private void notifyAuthor(ArticleDetailVO article, LoginUser actor, String type, String verb) {
        if (article.getAuthorId() == null || article.getAuthorId().equals(actor.getId())) {
            return;
        }
        notificationService.notify(article.getAuthorId(), actor.getId(), type, "ARTICLE", article.getId(),
                actor.getNickname() + " " + verb + "《" + article.getTitle() + "》");
    }
}
