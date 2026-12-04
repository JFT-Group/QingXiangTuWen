package com.qingxiang.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 审核者新建账号：用户名、昵称、初始密码；角色只作为初始权限模板。
 */
@Data
public class UserCreateRequest {

    @NotBlank(message = "请填写用户名")
    @Pattern(regexp = "^[A-Za-z0-9_]{4,50}$", message = "用户名需为 4–50 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请填写昵称")
    @Size(max = 50, message = "昵称最多 50 字")
    private String nickname;

    @NotBlank(message = "请填写初始密码")
    @Size(min = 6, max = 72, message = "密码长度需为 6–72 位")
    private String password;

    /** READER / CREATOR / REVIEWER，只决定初始权限模板；默认 READER（权限最小）。 */
    private String roleCode;
}
