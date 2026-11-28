package com.qingxiang.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 前台评论：一级评论携带一层回复。
 */
@Data
public class CommentVO {

    /** 评论 id */
    private Long id;

    /** 文章 id */
    private Long articleId;

    /** 评论人 id */
    private Long userId;

    /** 评论人昵称 */
    private String nickname;

    /** 评论人头像 */
    private String avatarUrl;

    /** 0 为一级评论 */
    private Long parentId;

    /** 评论正文 */
    private String content;

    /** VISIBLE / HIDDEN */
    private String status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 一层回复；一级评论才有 */
    private List<CommentVO> replies = new ArrayList<>();
}
