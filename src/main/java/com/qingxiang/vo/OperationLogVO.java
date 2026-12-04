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
}
