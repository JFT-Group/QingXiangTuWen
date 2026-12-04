package com.qingxiang.controller.page;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.OperationLogQuery;
import com.qingxiang.dto.PageResult;
import com.qingxiang.service.OperationLogService;
import com.qingxiang.vo.OperationLogVO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;

/**
 * 操作日志页（审核者）：只读列表 + 时间/操作人/动作/对象类型筛选。
 */
@Controller
public class LogAdminPageController {

    private static final int PAGE_SIZE = 30;

    private final OperationLogService operationLogService;

    public LogAdminPageController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping("/admin/logs")
    @RequirePermission("log:view")
    public String logs(@RequestParam(required = false) Long operatorId,
                       @RequestParam(required = false) String action,
                       @RequestParam(required = false) String targetType,
                       @RequestParam(required = false) String from,
                       @RequestParam(required = false) String to,
                       @RequestParam(required = false, defaultValue = "1") Integer page,
                       HttpServletRequest request,
                       Model model) {
        OperationLogQuery query = new OperationLogQuery();
        query.setOperatorId(operatorId);
        query.setAction(action);
        query.setTargetType(targetType);
        query.setFrom(from);
        query.setTo(to);
        query.setPage(page == null || page < 1 ? 1 : page);
        query.setSize(PAGE_SIZE);
        PageResult<OperationLogVO> result = operationLogService.query(query);
        long pages = result.getSize() <= 0 ? 0 : (result.getTotal() + result.getSize() - 1) / result.getSize();
        model.addAttribute("logs", result.getList());
        model.addAttribute("total", result.getTotal());
        model.addAttribute("page", result.getPage());
        model.addAttribute("pages", pages);
        model.addAttribute("operatorId", operatorId);
        model.addAttribute("action", action == null ? "" : action);
        model.addAttribute("targetType", targetType == null ? "" : targetType);
        model.addAttribute("from", from == null ? "" : from);
        model.addAttribute("to", to == null ? "" : to);
        model.addAttribute("active", "logs");
        PageSupport.common(model, request);
        return "admin-logs";
    }
}
