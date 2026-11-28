package com.qingxiang.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 关注关系：follower_id 关注 followee_id。
 */
@Data
@TableName("user_follow")
public class UserFollow {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关注者 */
    private Long followerId;

    /** 被关注者 */
    private Long followeeId;

    /** 关注时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
