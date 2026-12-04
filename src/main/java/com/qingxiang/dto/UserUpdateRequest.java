package com.qingxiang.dto;

import lombok.Data;

import javax.validation.constraints.Size;

/**
 * 编辑账号：用户名不可改；这里只允许改展示信息。
 */
@Data
public class UserUpdateRequest {

    @Size(max = 50, message = "昵称最多 50 字")
    private String nickname;

    @Size(max = 200, message = "简介最多 200 字")
    private String bio;
}
