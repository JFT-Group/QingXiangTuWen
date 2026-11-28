package com.qingxiang.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台评论治理列表项：带文章标题和评论人。
 */
@Data
public class AdminCommentVO {

    /** 评论 id */
    private Long id;

    /** 文章 id */
    private Long articleId;

    /** 文章标题 */
    private String articleTitle;

    /** 评论人 id */
    private Long userId;

    /** 评论人昵称 */
    private String nickname;

    /** 0 为一级评论 */
    private Long parentId;

    /** 评论正文 */
    private String content;

    /** VISIBLE / HIDDEN */
    private String status;

    /** 创建时间 */
    private LocalDateTime createTime;
}
