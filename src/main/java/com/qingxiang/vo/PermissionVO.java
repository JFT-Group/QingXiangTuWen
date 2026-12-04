package com.qingxiang.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 权限码目录项：授予页/权限矩阵用它渲染，granted 表示目标账号当前是否持有。
 */
@Data
@AllArgsConstructor
public class PermissionVO {

    private String code;

    private String name;

    private String description;

    /** 分组展示用：内容 / 评论 / 分类 / 账号 / 日志。 */
    private String group;

    private boolean granted;
}
