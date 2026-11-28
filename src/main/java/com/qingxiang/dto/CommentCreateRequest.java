package com.qingxiang.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 发表评论 / 回复的入参。
 */
@Data
public class CommentCreateRequest {

    /** 评论正文，1–500 字 */
    @NotBlank(message = "评论内容不能为空")
    @Size(min = 1, max = 500, message = "评论 1-500 字")
    private String content;

    /** 0 或不传表示一级评论；否则为一级评论 id */
    private Long parentId = 0L;
}
