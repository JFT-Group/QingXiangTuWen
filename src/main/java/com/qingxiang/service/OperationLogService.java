package com.qingxiang.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.OperationLogQuery;
import com.qingxiang.dto.PageResult;
import com.qingxiang.entity.OperationLog;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.OperationLogMapper;
import com.qingxiang.util.PageUtil;
import com.qingxiang.vo.OperationLogVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 审核/分类变更的操作日志适配器。
 *
 * <p>operation_log 归 A 所有；A 尚未提供写入口时，B 通过本服务追加，
 * 后续可由 A 接管同一接口而不影响 B 的调用方。</p>
 */
@Service
public class OperationLogService {

    private final OperationLogMapper operationLogMapper;

    public OperationLogService(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(LoginUser operator, String action, String targetType, Long targetId,
                       String result, String reason, String detail) {
        if (operator == null) {
            return;
        }
        OperationLog log = new OperationLog();
        log.setOperatorId(operator.getId());
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId == null ? 0L : targetId);
        log.setResult(result == null ? "SUCCESS" : result);
        log.setReason(reason);
        log.setDetail(detail);
        log.setIp(currentIp());
        log.setCreateTime(LocalDateTime.now());
        operationLogMapper.insert(log);
    }

    /**
     * 日志查询：只读、时间倒序；时间参数接受 ISO-8601 日期或日期时间，
     * 只给日期时 to 取当天 23:59:59。
     */
    public PageResult<OperationLogVO> query(OperationLogQuery query) {
        Page<OperationLogVO> page = new Page<>(PageUtil.page(query.getPage()),
                PageUtil.size(query.getSize()));
        operationLogMapper.selectAdminPage(page, query.getOperatorId(),
                blankToNull(query.getAction()), blankToNull(query.getTargetType()),
                parseTime(query.getFrom(), false), parseTime(query.getTo(), true));
        return PageResult.of(page);
    }

    private LocalDateTime parseTime(String raw, boolean endOfDay) {
        String value = blankToNull(raw);
        if (value == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException ignored) {
            // 只给日期时按下限/上限补齐，前端 <input type="date"> 不用带时间
        }
        try {
            LocalDate date = LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
            return endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, "时间格式需为 yyyy-MM-dd 或 ISO-8601");
        }
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String currentIp() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
