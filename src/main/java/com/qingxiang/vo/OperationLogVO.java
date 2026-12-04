package com.qingxiang.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志列表行：带操作人昵称，页面直接渲染，不再逐条查用户。
 */
@Data
public class OperationLogVO {

    private Long id;

    private Long operatorId;

    private String operatorName;

    private String action;

    private String targetType;

    private Long targetId;

    private String result;

    private String reason;

    private String detail;

    private String ip;

    private LocalDateTime createTime;

    /** 页面直接展示，避免 JSP 里做日期格式化的方言依赖。 */
    public String getCreateTimeText() {
        return createTime == null ? ""
                : createTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /** 动作码翻成人话；页面不再直接显示 ARTICLE_APPROVE 这种字符串。 */
    public String getActionText() {
        return ACTION_LABELS.getOrDefault(action, action);
    }

    /** 对象类型同样翻成人话。 */
    public String getTargetTypeText() {
        return TARGET_LABELS.getOrDefault(targetType, targetType);
    }

    /** 结果：SUCCESS / FAIL → 成功 / 失败。 */
    public String getResultText() {
        if ("SUCCESS".equals(result)) {
            return "成功";
        }
        return "FAIL".equals(result) ? "失败" : (result == null ? "" : result);
    }

    private static final java.util.Map<String, String> ACTION_LABELS = java.util.Map.ofEntries(
            java.util.Map.entry("LOGIN", "登录"),
            java.util.Map.entry("LOGOUT", "退出"),
            java.util.Map.entry("ARTICLE_APPROVE", "文章通过"),
            java.util.Map.entry("ARTICLE_REJECT", "文章驳回"),
            java.util.Map.entry("ARTICLE_UNPUBLISH", "文章下架"),
            java.util.Map.entry("ARTICLE_REPUBLISH", "文章重新上架"),
            java.util.Map.entry("ARTICLE_DELETE", "文章删除"),
            java.util.Map.entry("COMMENT_HIDE", "评论隐藏"),
            java.util.Map.entry("COMMENT_RESTORE", "评论恢复"),
            java.util.Map.entry("COMMENT_DELETE", "评论删除"),
            java.util.Map.entry("CATEGORY_CREATE", "分类新增"),
            java.util.Map.entry("CATEGORY_UPDATE", "分类编辑"),
            java.util.Map.entry("CATEGORY_SORT", "分类排序"),
            java.util.Map.entry("CATEGORY_STATUS", "分类启停"),
            java.util.Map.entry("CATEGORY_DELETE", "分类删除"),
            java.util.Map.entry("USER_CREATE", "账号新增"),
            java.util.Map.entry("USER_UPDATE", "账号编辑"),
            java.util.Map.entry("USER_DISABLE", "账号停用"),
            java.util.Map.entry("USER_ENABLE", "账号启用"),
            java.util.Map.entry("USER_PERMISSION_UPDATE", "权限调整"),
            java.util.Map.entry("USER_DELETE", "账号删除"));

    private static final java.util.Map<String, String> TARGET_LABELS = java.util.Map.of(
            "ARTICLE", "文章",
            "COMMENT", "评论",
            "CATEGORY", "分类",
            "USER", "账号");
}
