package com.qingxiang.dto;

import lombok.Data;

import java.util.List;

/**
 * 权限授予：整表覆盖，等价于勾选矩阵点保存。
 */
@Data
public class PermissionGrantRequest {

    private List<String> codes;
}
