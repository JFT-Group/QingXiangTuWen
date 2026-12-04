package com.qingxiang.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 改密请求：旧密码校验通过后整体轮换，连同当前会话一起失效。
 */
@Data
public class PasswordChangeRequest {

    @NotBlank(message = "请填写原密码")
    private String oldPassword;

    @NotBlank(message = "请填写新密码")
    @Size(min = 6, max = 72, message = "新密码长度需为 6–72 位")
    private String newPassword;
}
