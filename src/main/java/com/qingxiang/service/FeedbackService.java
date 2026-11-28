package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.ReaderFeedbackMapper;
import org.springframework.stereotype.Service;

/**
 * 减少推荐业务层：只影响当前账号，重复提交幂等。
 */
@Service
public class FeedbackService {

    private final ReaderFeedbackMapper readerFeedbackMapper;
    private final ArticleQueryService articleQueryService;

    /** 注入反馈 Mapper 与文章查询 */
    public FeedbackService(ReaderFeedbackMapper readerFeedbackMapper,
                           ArticleQueryService articleQueryService) {
        this.readerFeedbackMapper = readerFeedbackMapper;
        this.articleQueryService = articleQueryService;
    }

    /**
     * 减少推荐：文章必须已发布；重复提交不报错。
     */
    public void add(LoginUser user, Long articleId) {
        if (!articleQueryService.isPublished(articleId)) {
            throw new BusinessException(404, "内容不存在或已删除");
        }
        readerFeedbackMapper.insertIgnore(user.getId(), articleId);
    }

    /**
     * 取消减少推荐：幂等。
     */
    public void remove(LoginUser user, Long articleId) {
        readerFeedbackMapper.deleteByUserAndArticle(user.getId(), articleId);
    }
}
