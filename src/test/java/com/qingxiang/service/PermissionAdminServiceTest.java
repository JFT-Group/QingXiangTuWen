package com.qingxiang.service;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.entity.SysUser;
import com.qingxiang.entity.UserPermission;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.mapper.SysUserMapper;
import com.qingxiang.mapper.UserPermissionMapper;
import com.qingxiang.vo.PermissionVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 动态权限：授予 / 撤销 / 自锁保护 / 会话失效。
 */
class PermissionAdminServiceTest {

    private UserPermissionMapper userPermissionMapper;
    private SysUserMapper userMapper;
    private OperationLogService operationLogService;
    private PermissionAdminService service;

    @BeforeEach
    void setUp() {
        userPermissionMapper = mock(UserPermissionMapper.class);
        userMapper = mock(SysUserMapper.class);
        operationLogService = mock(OperationLogService.class);
        service = new PermissionAdminService(userPermissionMapper, userMapper, operationLogService);
    }

    @Test
    void grantInsertsOnlyTheDifferenceAndBumpsSession() {
        when(userMapper.selectById(3L)).thenReturn(user(3L));
        when(userPermissionMapper.selectCodes(3L))
                .thenReturn(List.of("article:create"), List.of("article:create", "article:review"));

        service.replace(operator(1L), 3L, Set.of("article:create", "article:review"));

        ArgumentCaptor<UserPermission> captor = ArgumentCaptor.forClass(UserPermission.class);
        verify(userPermissionMapper).insert(captor.capture());
        assertEquals("article:review", captor.getValue().getCode());
        assertEquals(1L, captor.getValue().getGrantedBy());
        verify(userMapper).update(eq(null), any());
        verify(operationLogService).record(any(), eq("USER_PERMISSION_UPDATE"), eq("USER"),
                eq(3L), eq("SUCCESS"), eq(null), anyString());
    }

    @Test
    void revokeDeletesRowAndBumpsSession() {
        when(userMapper.selectById(3L)).thenReturn(user(3L));
        when(userPermissionMapper.selectCodes(3L)).thenReturn(List.of("article:review"));

        service.replace(operator(1L), 3L, Set.of());

        verify(userPermissionMapper).delete(any());
        verify(userMapper).update(eq(null), any());
    }

    @Test
    void unchangedSetDoesNotTouchSessionOrLog() {
        when(userMapper.selectById(3L)).thenReturn(user(3L));
        when(userPermissionMapper.selectCodes(3L)).thenReturn(List.of("article:review"));

        service.replace(operator(1L), 3L, Set.of("article:review"));

        verify(userMapper, never()).update(any(), any());
        verify(userPermissionMapper, never()).insert(any(UserPermission.class));
        verify(operationLogService, never()).record(any(), anyString(), anyString(), any(), anyString(), any(), any());
    }

    @Test
    void cannotRevokeOwnUserManage() {
        when(userMapper.selectById(1L)).thenReturn(user(1L));
        when(userPermissionMapper.selectCodes(1L)).thenReturn(List.of("user:manage", "article:review"));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.replace(operator(1L), 1L, Set.of("article:review")));

        assertEquals(403, e.getStatus());
    }

    @Test
    void cannotRevokeLastUserManageHolder() {
        when(userMapper.selectById(2L)).thenReturn(user(2L));
        when(userPermissionMapper.selectCodes(2L)).thenReturn(List.of("user:manage"));
        when(userPermissionMapper.countHolders("user:manage")).thenReturn(1);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.replace(operator(1L), 2L, Set.of()));

        assertEquals(400, e.getStatus());
    }

    @Test
    void unknownCodeGets400() {
        when(userMapper.selectById(3L)).thenReturn(user(3L));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.replace(operator(1L), 3L, Set.of("article:destroy")));

        assertEquals(400, e.getStatus());
    }

    @Test
    void deletedUserGets404() {
        SysUser deleted = user(4L);
        deleted.setDeleted(1);
        when(userMapper.selectById(4L)).thenReturn(deleted);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.replace(operator(1L), 4L, Set.of()));

        assertEquals(404, e.getStatus());
    }

    @Test
    void catalogMarksGrantedCodes() {
        when(userPermissionMapper.selectCodes(3L)).thenReturn(List.of("article:review"));

        List<PermissionVO> catalog = service.catalog(3L);

        assertEquals(11, catalog.size());
        PermissionVO review = catalog.stream()
                .filter(item -> "article:review".equals(item.getCode()))
                .findFirst().orElseThrow();
        assertTrue(review.isGranted());
        assertFalse(catalog.stream()
                .filter(item -> "user:manage".equals(item.getCode()))
                .findFirst().orElseThrow().isGranted());
    }

    @Test
    void seedFromRoleSkipsUnknownCodes() {
        service.seedFromRole(5L, List.of("article:create", "article:destroy"));

        verify(userPermissionMapper, times(1)).insert(any(UserPermission.class));
    }

    private LoginUser operator(Long id) {
        return new LoginUser(id, "reviewer", "审核员", 3L, "REVIEWER", 0, Set.of("user:manage"));
    }

    private SysUser user(Long id) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername("u" + id);
        user.setNickname("用户" + id);
        user.setDeleted(0);
        user.setStatus(1);
        user.setSessionVersion(0);
        return user;
    }
}
