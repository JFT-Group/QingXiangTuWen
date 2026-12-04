package com.qingxiang.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.UserCreateRequest;
import com.qingxiang.dto.UserStatusRequest;
import com.qingxiang.dto.UserUpdateRequest;
import com.qingxiang.entity.SysRole;
import com.qingxiang.entity.SysUser;
import com.qingxiang.entity.UserPermission;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.SysUserMapper;
import com.qingxiang.mapper.UserPermissionMapper;
import com.qingxiang.util.PageUtil;
import com.qingxiang.util.PasswordUtil;
import com.qingxiang.util.PermissionCatalog;
import com.qingxiang.vo.AdminUserVO;
import com.qingxiang.vo.PermissionChipVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 账号与权限管理（审核者）：查询、新增、编辑、停用/启用、删除。
 *
 * <p>与本项目原分工的差别：这里不再「分配角色」，改由
 * {@link PermissionAdminService} 逐条授予权限；role 只作为新建账号时的初始模板。
 * 保护规则从「最后一名审核者」推广为「最后一名持有 user:manage 的账号」。</p>
 */
@Service
public class UserAdminService {

    private static final int STATUS_ACTIVE = 1;
    private static final int STATUS_DISABLED = 0;
    private static final String TEMPLATE_ROLE = "READER";

    private final SysUserMapper userMapper;
    private final UserPermissionMapper userPermissionMapper;
    private final UserService userService;
    private final PermissionAdminService permissionAdminService;
    private final OperationLogService operationLogService;

    public UserAdminService(SysUserMapper userMapper,
                            UserPermissionMapper userPermissionMapper,
                            UserService userService,
                            PermissionAdminService permissionAdminService,
                            OperationLogService operationLogService) {
        this.userMapper = userMapper;
        this.userPermissionMapper = userPermissionMapper;
        this.userService = userService;
        this.permissionAdminService = permissionAdminService;
        this.operationLogService = operationLogService;
    }

    public PageResult<AdminUserVO> page(String keyword, String roleCode, String status,
                                        Integer page, Integer size) {
        Page<AdminUserVO> query = new Page<>(PageUtil.page(page), PageUtil.size(size));
        Integer statusCode = toStatusCode(status);
        userMapper.selectAdminPage(query, normalize(keyword), normalize(roleCode), statusCode);
        fillPermissions(query.getRecords());
        return PageResult.of(query);
    }

    public AdminUserVO detail(Long id) {
        SysUser user = requireUser(id);
        AdminUserVO vo = toVO(user);
        vo.setPermissions(permissionAdminService.codesOf(user.getId()));
        vo.setPermissionChips(chipsOf(vo.getPermissions()));
        return vo;
    }

    /** 新增账号：默认 READER 模板 = 零权限，审核者随后按需授予。 */
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVO create(LoginUser operator, UserCreateRequest request) {
        requireOperator(operator);
        String username = request.getUsername().trim();
        if (userService.findByUsername(username) != null) {
            throw new BusinessException(400, "用户名已被占用");
        }
        String roleCode = normalize(request.getRoleCode());
        SysRole role = userService.findRoleByCode(roleCode == null ? TEMPLATE_ROLE : roleCode);
        if (role == null) {
            throw new BusinessException(400, "未知角色：" + roleCode);
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(PasswordUtil.encode(request.getPassword()));
        user.setSalt("");
        user.setNickname(request.getNickname().trim());
        user.setFollowerCount(0);
        user.setFollowingCount(0);
        user.setRoleId(role.getId());
        user.setStatus(STATUS_ACTIVE);
        user.setSessionVersion(0);
        user.setDeleted(0);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(400, "用户名已被占用");
        }
        permissionAdminService.seedFromRole(user.getId(),
                userService.roleTemplateCodes(role.getId()));
        operationLogService.record(operator, "USER_CREATE", "USER", user.getId(),
                "SUCCESS", null, "用户名 " + user.getUsername() + "，初始模板 " + role.getName());
        return detail(user.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public AdminUserVO update(LoginUser operator, Long id, UserUpdateRequest request) {
        requireOperator(operator);
        SysUser target = requireUser(id);
        String nickname = request.getNickname() == null ? null : request.getNickname().trim();
        if (nickname != null && nickname.isEmpty()) {
            throw new BusinessException(400, "昵称不能为空");
        }
        String bio = request.getBio() == null ? null : request.getBio().trim();
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, target.getId())
                .set(nickname != null, SysUser::getNickname, nickname)
                .set(request.getBio() != null, SysUser::getBio, bio == null || bio.isEmpty() ? null : bio));
        operationLogService.record(operator, "USER_UPDATE", "USER", target.getId(),
                "SUCCESS", null, "昵称改为 " + (nickname == null ? target.getNickname() : nickname));
        return detail(target.getId());
    }

    /** 停用必须写理由；不能停用自己，也不能停用最后一名权限管理者。 */
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVO changeStatus(LoginUser operator, Long id, UserStatusRequest request) {
        requireOperator(operator);
        SysUser target = requireUser(id);
        String status = normalize(request.getStatus());
        if (!"ACTIVE".equals(status) && !"DISABLED".equals(status)) {
            throw new BusinessException(400, "状态只能是 ACTIVE 或 DISABLED");
        }
        int targetStatus = "ACTIVE".equals(status) ? STATUS_ACTIVE : STATUS_DISABLED;
        if (Objects.equals(target.getStatus(), targetStatus)) {
            return detail(target.getId());
        }
        String reason = normalize(request.getReason());
        if (targetStatus == STATUS_DISABLED) {
            if (reason == null) {
                throw new BusinessException(400, "停用账号必须填写理由");
            }
            if (target.getId().equals(operator.getId())) {
                throw new BusinessException(403, "不能停用自己的账号");
            }
            assertNotLastManager(target, "停用");
        }

        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, target.getId())
                .set(SysUser::getStatus, targetStatus)
                .set(SysUser::getStatusReason, targetStatus == STATUS_DISABLED ? reason : null));
        permissionAdminService.bumpSessionVersion(target.getId());
        operationLogService.record(operator,
                targetStatus == STATUS_DISABLED ? "USER_DISABLE" : "USER_ENABLE",
                "USER", target.getId(), "SUCCESS", reason, "用户名 " + target.getUsername());
        return detail(target.getId());
    }

    /** 逻辑删除：需理由；不能删自己；不能删最后一名权限管理者。 */
    @Transactional(rollbackFor = Exception.class)
    public void delete(LoginUser operator, Long id, String reason) {
        requireOperator(operator);
        SysUser target = requireUser(id);
        String cleanReason = normalize(reason);
        if (cleanReason == null) {
            throw new BusinessException(400, "删除账号必须填写理由");
        }
        if (target.getId().equals(operator.getId())) {
            throw new BusinessException(403, "不能删除自己的账号");
        }
        assertNotLastManager(target, "删除");
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, target.getId())
                .set(SysUser::getDeleted, 1));
        permissionAdminService.bumpSessionVersion(target.getId());
        operationLogService.record(operator, "USER_DELETE", "USER", target.getId(),
                "SUCCESS", cleanReason, "用户名 " + target.getUsername());
    }

    /** 目标账号是否是最后一名 user:manage 持有者；是则拒绝停用/删除。 */
    private void assertNotLastManager(SysUser target, String action) {
        if (!permissionAdminService.codesOf(target.getId()).contains(PermissionAdminService.MANAGE_CODE)) {
            return;
        }
        if (userPermissionMapper.countHolders(PermissionAdminService.MANAGE_CODE) <= 1) {
            throw new BusinessException(400, "至少保留一名权限管理者，不能" + action + "该账号");
        }
    }

    private void fillPermissions(List<AdminUserVO> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (AdminUserVO row : rows) {
            ids.add(row.getId());
        }
        Map<Long, Set<String>> byUser = new HashMap<>();
        for (UserPermission row : userPermissionMapper.selectByUserIds(ids)) {
            byUser.computeIfAbsent(row.getUserId(), key -> new LinkedHashSet<>()).add(row.getCode());
        }
        for (AdminUserVO row : rows) {
            List<String> codes = new ArrayList<>(byUser.getOrDefault(row.getId(), Set.of()));
            row.setPermissions(codes);
            row.setPermissionChips(chipsOf(codes));
        }
    }

    /** 权限码 → 展示标签（短标签 + 完整名），页面不显示 code。 */
    private List<PermissionChipVO> chipsOf(List<String> codes) {
        List<PermissionChipVO> chips = new ArrayList<>();
        if (codes == null) {
            return chips;
        }
        for (String code : codes) {
            chips.add(new PermissionChipVO(code,
                    PermissionCatalog.shortName(code), PermissionCatalog.nameOf(code)));
        }
        return chips;
    }

    private AdminUserVO toVO(SysUser user) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatarUrl(user.getAvatarUrl());
        vo.setBio(user.getBio());
        vo.setStatus(Objects.equals(user.getStatus(), STATUS_ACTIVE) ? "ACTIVE" : "DISABLED");
        vo.setStatusReason(user.getStatusReason());
        vo.setCreateTime(user.getCreateTime());
        SysRole role = userService.findRole(user.getRoleId());
        if (role != null) {
            vo.setRoleCode(role.getCode());
            vo.setRoleName(role.getName());
        }
        return vo;
    }

    private Integer toStatusCode(String status) {
        String normalized = normalize(status);
        if (normalized == null) {
            return null;
        }
        if ("ACTIVE".equals(normalized)) {
            return STATUS_ACTIVE;
        }
        if ("DISABLED".equals(normalized)) {
            return STATUS_DISABLED;
        }
        throw new BusinessException(400, "状态只能是 ACTIVE 或 DISABLED");
    }

    private SysUser requireUser(Long id) {
        SysUser user = id == null ? null : userService.findById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
    }

    private void requireOperator(LoginUser operator) {
        if (operator == null) {
            throw new BusinessException(401, "未登录");
        }
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
