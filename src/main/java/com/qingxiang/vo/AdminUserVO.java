package com.qingxiang.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 账号与权限管理列表的一行：账号信息 + 当前持有的权限码。
 */
@Data
public class AdminUserVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatarUrl;

    private String bio;

    /** 初始角色，仅作展示；鉴权看 permissions。 */
    private String roleCode;

    private String roleName;

    /** ACTIVE / DISABLED */
    private String status;

    private String statusReason;

    private LocalDateTime createTime;

    private List<String> permissions;

    /** 列表展示用：短标签 + 完整名，避免页面出现权限码。 */
    private List<PermissionChipVO> permissionChips;

    /** 页面直接展示，避免 JSP 里做日期格式化的方言依赖。 */
    public String getCreateTimeText() {
        return createTime == null ? ""
                : createTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }
}
