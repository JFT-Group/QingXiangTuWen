package com.qingxiang.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 停用 / 启用账号：停用必须写理由，登录时据此提示用户。
 */
@Data
public class UserStatusRequest {

    @NotBlank(message = "请选择目标状态")
    private String status;

    @Size(max = 200, message = "理由最多 200 字")
    private String reason;
}
