package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.UserCreateRequest;
import com.qingxiang.dto.UserStatusRequest;
import com.qingxiang.entity.SysRole;
import com.qingxiang.entity.SysUser;
import com.qingxiang.entity.UserPermission;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.SysUserMapper;
import com.qingxiang.mapper.UserPermissionMapper;
import com.qingxiang.vo.AdminUserVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号管理：新建默认最小权限、停用理由、自锁与最后管理者保护。
 */
class UserAdminServiceTest {

    private SysUserMapper userMapper;
    private UserPermissionMapper userPermissionMapper;
    private UserService userService;
    private PermissionAdminService permissionAdminService;
    private OperationLogService operationLogService;
    private UserAdminService service;

    @BeforeEach
    void setUp() {
        userMapper = mock(SysUserMapper.class);
        userPermissionMapper = mock(UserPermissionMapper.class);
        userService = mock(UserService.class);
        permissionAdminService = mock(PermissionAdminService.class);
        operationLogService = mock(OperationLogService.class);
        service = new UserAdminService(userMapper, userPermissionMapper, userService,
                permissionAdminService, operationLogService);
    }

    @Test
    void createDefaultsToReaderTemplateAndZeroCodes() {
        UserCreateRequest request = new UserCreateRequest();
        request.setUsername("reader01");
        request.setNickname("读者一");
        request.setPassword("123456");
        when(userService.findByUsername("reader01")).thenReturn(null);
        when(userService.findRoleByCode("READER")).thenReturn(role(1L, "READER"));
        when(userService.roleTemplateCodes(1L)).thenReturn(List.of());
        when(userMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, SysUser.class).setId(7L);
            return 1;
        });
        when(userService.findById(7L)).thenReturn(user(7L, "reader01", 1));

        AdminUserVO vo = service.create(operator(1L), request);

        assertEquals("reader01", vo.getUsername());
        verify(permissionAdminService).seedFromRole(eq(7L), eq(List.of()));
        verify(operationLogService).record(any(), eq("USER_CREATE"), eq("USER"), eq(7L),
                eq("SUCCESS"), eq(null), anyString());
    }

    @Test
    void duplicateUsernameGets400() {
        UserCreateRequest request = new UserCreateRequest();
        request.setUsername("reader01");
        request.setNickname("读者一");
        request.setPassword("123456");
        when(userService.findByUsername("reader01")).thenReturn(user(3L, "reader01", 1));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.create(operator(1L), request));
        assertEquals(400, e.getStatus());
    }

    @Test
    void disableWithoutReasonGets400() {
        when(userService.findById(3L)).thenReturn(user(3L, "reader01", 1));
        UserStatusRequest request = new UserStatusRequest();
        request.setStatus("DISABLED");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeStatus(operator(1L), 3L, request));
        assertEquals(400, e.getStatus());
    }

    @Test
    void cannotDisableSelf() {
        when(userService.findById(1L)).thenReturn(user(1L, "reviewer", 1));
        UserStatusRequest request = new UserStatusRequest();
        request.setStatus("DISABLED");
        request.setReason("手滑");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeStatus(operator(1L), 1L, request));
        assertEquals(403, e.getStatus());
    }

    @Test
    void cannotDisableLastManager() {
        when(userService.findById(2L)).thenReturn(user(2L, "reviewer2", 1));
        when(permissionAdminService.codesOf(2L)).thenReturn(List.of("user:manage"));
        when(userPermissionMapper.countHolders("user:manage")).thenReturn(1);
        UserStatusRequest request = new UserStatusRequest();
        request.setStatus("DISABLED");
        request.setReason("违规");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeStatus(operator(1L), 2L, request));
        assertEquals(400, e.getStatus());
    }

    @Test
    void disableWritesReasonAndBumpsSession() {
        SysUser target = user(3L, "reader01", 1);
        when(userService.findById(3L)).thenReturn(target);
        when(permissionAdminService.codesOf(3L)).thenReturn(List.of());
        when(userService.findRole(3L)).thenReturn(role(1L, "READER"));
        UserStatusRequest request = new UserStatusRequest();
        request.setStatus("DISABLED");
        request.setReason("  多次违规  ");

        service.changeStatus(operator(1L), 3L, request);

        verify(userMapper).update(eq(null), any());
        verify(permissionAdminService).bumpSessionVersion(3L);
        verify(operationLogService).record(any(), eq("USER_DISABLE"), eq("USER"), eq(3L),
                eq("SUCCESS"), eq("多次违规"), anyString());
    }

    @Test
    void cannotDeleteSelf() {
        when(userService.findById(1L)).thenReturn(user(1L, "reviewer", 1));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.delete(operator(1L), 1L, "清理"));
        assertEquals(403, e.getStatus());
    }

    @Test
    void deleteWithoutReasonGets400() {
        when(userService.findById(3L)).thenReturn(user(3L, "reader01", 1));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.delete(operator(1L), 3L, "  "));
        assertEquals(400, e.getStatus());
    }

    @Test
    void pageFillsPermissionsWithoutNPlusOne() {
        when(userMapper.selectAdminPage(any(), eq(null), eq(null), eq(null)))
                .thenAnswer(invocation -> {
                    com.baomidou.mybatisplus.extension.plugins.pagination.Page<AdminUserVO> page =
                            invocation.getArgument(0);
                    page.setRecords(List.of(vo(2L), vo(3L)));
                    page.setTotal(2);
                    return page;
                });
        UserPermission p1 = permission(2L, "article:review");
        when(userPermissionMapper.selectByUserIds(any())).thenReturn(List.of(p1));

        PageResult<AdminUserVO> result = service.page(null, null, null, 1, 10);

        assertEquals(2, result.getList().size());
        assertTrue(result.getList().get(0).getPermissions().contains("article:review"));
        assertTrue(result.getList().get(1).getPermissions().isEmpty());
        verify(userPermissionMapper, never()).selectCodes(any());
    }

    private LoginUser operator(Long id) {
        return new LoginUser(id, "reviewer", "审核员", 3L, "REVIEWER", 0, Set.of("user:manage"));
    }

    private SysUser user(Long id, String username, int status) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setNickname("用户" + id);
        user.setRoleId(1L);
        user.setStatus(status);
        user.setDeleted(0);
        user.setSessionVersion(0);
        return user;
    }

    private SysRole role(Long id, String code) {
        SysRole role = new SysRole();
        role.setId(id);
        role.setCode(code);
        role.setName(code);
        return role;
    }

    private AdminUserVO vo(Long id) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(id);
        vo.setUsername("u" + id);
        return vo;
    }

    private UserPermission permission(Long userId, String code) {
        UserPermission permission = new UserPermission();
        permission.setUserId(userId);
        permission.setCode(code);
        return permission;
    }
}
