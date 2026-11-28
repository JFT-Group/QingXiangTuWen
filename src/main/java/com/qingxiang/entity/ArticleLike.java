package com.qingxiang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 点赞关系。唯一键 (user_id, article_id) 保证重复点赞幂等。
 */
@Data
@TableName("article_like")
public class ArticleLike {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 点赞用户 */
    private Long userId;

    /** 被点赞文章 */
    private Long articleId;

    /** 点赞时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
