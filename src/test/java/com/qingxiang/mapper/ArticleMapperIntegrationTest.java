package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.config.SpringConfig;
import com.qingxiang.dto.ArticleQuery;
import com.qingxiang.entity.Article;
import com.qingxiang.vo.ArticleCardVO;
import com.qingxiang.vo.ArticleDetailVO;
import com.qingxiang.vo.ArticleEditVO;
import com.qingxiang.vo.MineCountVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringJUnitConfig(SpringConfig.class)
@Transactional
class ArticleMapperIntegrationTest {

    @Autowired
    private ArticleMapper articleMapper;

    @Test
    void feedJoinsAuthorAndCategoryInOneQuery() {
        ArticleQuery query = new ArticleQuery();
        query.setSort("latest");
        Page<ArticleCardVO> page = new Page<>(1, 5);

        articleMapper.selectFeed(page, query, null);

        assertFalse(page.getRecords().isEmpty());
        ArticleCardVO first = page.getRecords().get(0);
        assertEquals("PUBLISHED", first.getStatus());
        assertNotNull(first.getAuthorName());
        assertNotNull(first.getCoverColor());
    }

    @Test
    void detailReturnsFieldsForAnExistingPublishedArticle() {
        Page<ArticleCardVO> page = new Page<>(1, 1);
        articleMapper.selectFeed(page, new ArticleQuery(), null);
        assertFalse(page.getRecords().isEmpty());

        ArticleCardVO card = page.getRecords().get(0);
        ArticleDetailVO detail = articleMapper.selectDetail(card.getId());

        assertNotNull(detail);
        assertEquals(card.getTitle(), detail.getTitle());
        assertNotNull(detail.getAuthorName());
        assertNotNull(detail.getCategoryName());
        assertEquals("PUBLISHED", detail.getStatus());
    }

    @Test
    void editViewReturnsAnExistingDraft() {
        Article draft = articleMapper.selectOne(Wrappers.<Article>lambdaQuery()
                .eq(Article::getStatus, 0)
                .eq(Article::getDeleted, 0)
                .last("LIMIT 1"));
        assertNotNull(draft);

        ArticleEditVO edit = articleMapper.selectEdit(draft.getId());

        assertNotNull(edit);
        assertEquals("DRAFT", edit.getStatus());
        assertNotNull(edit.getTitle());
    }

    @Test
    void mineCountsGroupByStatusForAnExistingAuthor() {
        Article article = articleMapper.selectOne(Wrappers.<Article>lambdaQuery()
                .eq(Article::getDeleted, 0)
                .last("LIMIT 1"));
        assertNotNull(article);

        List<MineCountVO> counts = articleMapper.countMine(article.getAuthorId());

        assertFalse(counts.isEmpty());
        assertFalse(counts.stream().allMatch(c -> c.getCount() == 0));
    }
}
