package com.qingxiang.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知列表项：带触发人信息与站内跳转地址。
 */
@Data
public class NotificationVO {

    private Long id;

    /** 触发人；系统通知为空 */
    private Long actorId;

    /** 触发人昵称 */
    private String actorName;

    /** 触发人头像 */
    private String actorAvatar;

    /** FOLLOW / LIKE / FAVORITE / COMMENT / REPLY / ARTICLE_APPROVED ... */
    private String type;

    /** ARTICLE / COMMENT / USER */
    private String targetType;

    /** 目标 id；COMMENT 时是评论 id */
    private Long targetId;

    private String content;

    /** 是否已读 */
    private Boolean isRead;

    private LocalDateTime createTime;

    /** 评论通知对应的文章 id，用于跳转 */
    private Long relatedArticleId;

    /** 点击通知跳转的站内地址（不含上下文路径） */
    private String link;
}
