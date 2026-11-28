package com.qingxiang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论 / 回复。parent_id = 0 表示一级评论，否则指向一级评论 id。
 * deleted 逻辑删除，status 1 可见 / 0 已隐藏。
 */
@Data
@TableName("comment")
public class Comment {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属文章 */
    private Long articleId;

    /** 评论人 */
    private Long userId;

    /** 0 为一级评论；否则为一级评论 id */
    private Long parentId;

    /** 评论正文，业务限制 1–500 字 */
    private String content;

    /** 1 可见 / 0 已隐藏 */
    private Integer status;

    /** 0 正常 / 1 已删除 */
    private Integer deleted;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
