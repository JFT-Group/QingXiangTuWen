package com.qingxiang.controller.api;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.OperationLogQuery;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.Result;
import com.qingxiang.service.OperationLogService;
import com.qingxiang.vo.OperationLogVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志（审核者）：只读查询，没有任何写接口。
 */
@RestController
@RequestMapping("/api/v1/admin/logs")
public class AdminLogApiController {

    private final OperationLogService operationLogService;

    public AdminLogApiController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping
    @RequirePermission("log:view")
    public Result<PageResult<OperationLogVO>> list(
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        OperationLogQuery query = new OperationLogQuery();
        query.setOperatorId(operatorId);
        query.setAction(action);
        query.setTargetType(targetType);
        query.setFrom(from);
        query.setTo(to);
        query.setPage(page);
        query.setSize(size);
        return Result.ok(operationLogService.query(query));
    }
}
