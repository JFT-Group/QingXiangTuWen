package com.qingxiang.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.entity.SysUser;
import com.qingxiang.entity.UserPermission;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.SysUserMapper;
import com.qingxiang.mapper.UserPermissionMapper;
import com.qingxiang.util.PermissionCatalog;
import com.qingxiang.util.SessionUtil;
import com.qingxiang.vo.PermissionVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 动态权限：把「角色决定权限」改成「账号逐条持有权限」。
 *
 * <p>鉴权只读 user_permission；角色只作为新建账号时的初始模板与展示标签。
 * 授予 / 撤销后目标账号 session_version + 1，旧会话下一次请求即失效，新权限立刻生效。</p>
 *
 * <p>自锁保护：不能收回自己的 user:manage；也不能收回最后一名持有者的 user:manage。</p>
 */
@Service
public class PermissionAdminService {

    public static final String MANAGE_CODE = "user:manage";

    private final UserPermissionMapper userPermissionMapper;
    private final SysUserMapper userMapper;
    private final OperationLogService operationLogService;

    public PermissionAdminService(UserPermissionMapper userPermissionMapper,
                                  SysUserMapper userMapper,
                                  OperationLogService operationLogService) {
        this.userPermissionMapper = userPermissionMapper;
        this.userMapper = userMapper;
        this.operationLogService = operationLogService;
    }

    /** 账号当前持有的权限码。 */
    public List<String> codesOf(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return userPermissionMapper.selectCodes(userId);
    }

    /** 授予页目录：全部权限码 + 目标账号是否持有。 */
    public List<PermissionVO> catalog(Long userId) {
        return PermissionCatalog.describeAll(codesOf(userId));
    }

    /**
     * 用新集合覆盖账号权限（前端勾选矩阵整表提交）。
     * 只做差量写入；权限没变则不踢会话、不写日志。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<String> replace(LoginUser operator, Long userId, Collection<String> codes) {
        requireOperator(operator);
        SysUser target = requireUser(userId);
        Set<String> desired = normalize(codes);
        List<String> current = codesOf(userId);

        List<String> added = new ArrayList<>();
        for (String code : desired) {
            if (!current.contains(code)) {
                added.add(code);
            }
        }
        List<String> removed = new ArrayList<>();
        for (String code : current) {
            if (!desired.contains(code)) {
                removed.add(code);
            }
        }
        if (added.isEmpty() && removed.isEmpty()) {
            return current;
        }

        if (removed.contains(MANAGE_CODE)) {
            assertManagerLeft(operator, target);
        }

        for (String code : added) {
            UserPermission row = new UserPermission();
            row.setUserId(target.getId());
            row.setCode(code);
            row.setGrantedBy(operator.getId());
            userPermissionMapper.insert(row);
        }
        for (String code : removed) {
            userPermissionMapper.delete(Wrappers.<UserPermission>lambdaQuery()
                    .eq(UserPermission::getUserId, target.getId())
                    .eq(UserPermission::getCode, code));
        }

        bumpSessionVersion(target.getId());
        operationLogService.record(operator, "USER_PERMISSION_UPDATE", "USER", target.getId(),
                "SUCCESS", null, describeChange(added, removed));
        // 改的是自己：会话里的旧票跟着换新，否则下一次请求就被判「未登录」
        if (target.getId().equals(operator.getId())) {
            SessionUtil.refreshLoginUser(new LoginUser(operator.getId(), operator.getUsername(),
                    operator.getNickname(), operator.getRoleId(), operator.getRoleCode(),
                    operator.getSessionVersion() + 1, Set.copyOf(codesOf(userId))));
        }
        return codesOf(userId);
    }

    /** 日志 detail 说人话：授予「审核图文」，收回「分类管理」。 */
    private String describeChange(List<String> added, List<String> removed) {
        StringBuilder text = new StringBuilder();
        if (!added.isEmpty()) {
            text.append("授予 ").append(names(added));
        }
        if (!removed.isEmpty()) {
            if (text.length() > 0) {
                text.append("；");
            }
            text.append("收回 ").append(names(removed));
        }
        return text.toString();
    }

    private String names(List<String> codes) {
        List<String> names = new ArrayList<>();
        for (String code : codes) {
            names.add(PermissionCatalog.nameOf(code));
        }
        return String.join("、", names);
    }

    /** 新建账号时按角色模板复制一份初始权限；READER 模板为空 = 权限最小。 */
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = Exception.class)
    public void seedFromRole(Long userId, List<String> templateCodes) {
        if (userId == null || templateCodes == null) {
            return;
        }
        for (String code : templateCodes) {
            if (!PermissionCatalog.isKnown(code)) {
                continue;
            }
            UserPermission row = new UserPermission();
            row.setUserId(userId);
            row.setCode(code);
            userPermissionMapper.insert(row);
        }
    }

    /** 停用 / 删除 / 改角色都要让旧会话失效，这里统一收口。 */
    public void bumpSessionVersion(Long userId) {
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, userId)
                .setSql("session_version = session_version + 1"));
    }

    private Set<String> normalize(Collection<String> codes) {
        Set<String> result = new LinkedHashSet<>();
        if (codes == null) {
            return result;
        }
        for (String raw : codes) {
            String code = raw == null ? "" : raw.trim();
            if (code.isEmpty()) {
                continue;
            }
            if (!PermissionCatalog.isKnown(code)) {
                throw new BusinessException(400, "未知权限码：" + code);
            }
            result.add(code);
        }
        return result;
    }

    private void assertManagerLeft(LoginUser operator, SysUser target) {
        if (target.getId().equals(operator.getId())) {
            throw new BusinessException(403, "不能收回自己的用户管理权限");
        }
        if (userPermissionMapper.countHolders(MANAGE_CODE) <= 1) {
            throw new BusinessException(400, "至少保留一名用户管理者，不能收回最后一人");
        }
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        if (user == null || Integer.valueOf(1).equals(user.getDeleted())) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private void requireOperator(LoginUser operator) {
        if (operator == null) {
            throw new BusinessException(401, "未登录");
        }
    }
}
