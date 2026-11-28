package com.qingxiang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收藏关系。唯一键 (user_id, article_id) 保证重复收藏幂等。
 */
@Data
@TableName("article_favorite")
public class ArticleFavorite {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 收藏用户 */
    private Long userId;

    /** 被收藏文章 */
    private Long articleId;

    /** 收藏时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
