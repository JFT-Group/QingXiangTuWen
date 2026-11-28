package com.qingxiang.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 减少推荐 / 恢复推荐的入参。
 */
@Data
public class FeedbackRequest {

    /** 文章 id */
    @NotNull(message = "文章不能为空")
    private Long articleId;
}
