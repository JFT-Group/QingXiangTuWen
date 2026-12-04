package com.qingxiang.dto;

import lombok.Data;

/**
 * 操作日志查询条件：时间范围、操作人、动作、对象类型 + 分页。
 */
@Data
public class OperationLogQuery {

    private Long operatorId;

    private String action;

    private String targetType;

    /** ISO-8601 本地时间，如 2026-11-18T00:00。 */
    private String from;

    private String to;

    private Integer page = 1;

    private Integer size = 20;
}
