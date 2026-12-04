package com.qingxiang.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 账号列表里的权限标签：短标签用于一行排列，完整名放在 title 里，不暴露权限码。
 */
@Data
@AllArgsConstructor
public class PermissionChipVO {

    private String code;

    /** 2–3 字短标签，如「发布」「上下架」。 */
    private String shortName;

    /** 完整中文名，如「发布图文」，作为鼠标悬停提示。 */
    private String name;
}
