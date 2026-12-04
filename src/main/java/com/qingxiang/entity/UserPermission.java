package com.qingxiang.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号权限：鉴权的唯一来源。
 *
 * <p>sys_role / sys_permission 只是初始模板与展示标签；这里才是某个账号实际持有的权限码。
 * 授予 / 撤销由审核者在「账号与权限」页操作，变更后对方 session_version + 1 立即生效。</p>
 */
@Data
@TableName("user_permission")
public class UserPermission {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 权限码，如 article:review。 */
    private String code;

    /** 授予人；种子 / 注册时按模板写入为 null。 */
    private Long grantedBy;

    private LocalDateTime createTime;
}
