package com.qingxiang.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 审核者隐藏 / 恢复评论的入参。
 */
@Data
public class CommentStatusRequest {

    /** VISIBLE / HIDDEN */
    @NotBlank(message = "状态不能为空")
    private String status;

    /** 治理理由，可选 */
    @Size(max = 500, message = "理由最多 500 字")
    private String reason;
}
