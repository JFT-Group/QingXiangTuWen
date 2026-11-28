package com.qingxiang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 读者反馈：用户对文章选择“减少推荐”，只影响当前账号。
 */
@Data
@TableName("reader_feedback")
public class ReaderFeedback {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 反馈用户 */
    private Long userId;

    /** 被减少推荐的文章 */
    private Long articleId;

    /** 反馈时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
