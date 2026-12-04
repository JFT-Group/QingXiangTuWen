package com.qingxiang.controller.api;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.PageResult;
import com.qingxiang.dto.PermissionGrantRequest;
import com.qingxiang.dto.Result;
import com.qingxiang.dto.UserCreateRequest;
import com.qingxiang.dto.UserStatusRequest;
import com.qingxiang.dto.UserUpdateRequest;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.PermissionAdminService;
import com.qingxiang.service.UserAdminService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.AdminUserVO;
import com.qingxiang.vo.PermissionVO;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 账号与权限管理（审核者）：查询、新增、编辑、停用/删除，以及动态权限授予。
 *
 * <p>与旧接口文档的差别：原「调整角色」接口被「授予权限」取代，
 * 因为鉴权已改成账号逐条持有权限码。</p>
 */
@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserApiController {

    private final UserAdminService userAdminService;
    private final PermissionAdminService permissionAdminService;

    public AdminUserApiController(UserAdminService userAdminService,
                                  PermissionAdminService permissionAdminService) {
        this.userAdminService = userAdminService;
        this.permissionAdminService = permissionAdminService;
    }

    @GetMapping
    @RequirePermission("user:manage")
    public Result<PageResult<AdminUserVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "10") Integer size) {
        return Result.ok(userAdminService.page(keyword, roleCode, status, page, size));
    }

    @PostMapping
    @RequirePermission("user:manage")
    public Result<AdminUserVO> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.ok(userAdminService.create(requireLogin(), request));
    }

    @GetMapping("/{id}")
    @RequirePermission("user:manage")
    public Result<AdminUserVO> detail(@PathVariable Long id) {
        return Result.ok(userAdminService.detail(id));
    }

    @PutMapping("/{id}")
    @RequirePermission("user:manage")
    public Result<AdminUserVO> update(@PathVariable Long id,
                                      @Valid @RequestBody UserUpdateRequest request) {
        return Result.ok(userAdminService.update(requireLogin(), id, request));
    }

    @PutMapping("/{id}/status")
    @RequirePermission("user:manage")
    public Result<AdminUserVO> status(@PathVariable Long id,
                                      @Valid @RequestBody UserStatusRequest request) {
        return Result.ok(userAdminService.changeStatus(requireLogin(), id, request));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("user:manage")
    public Result<Void> delete(@PathVariable Long id,
                               @RequestParam(required = false) String reason) {
        userAdminService.delete(requireLogin(), id, reason);
        return Result.ok();
    }

    /** 权限矩阵：全部权限码 + 目标账号是否持有。 */
    @GetMapping("/{id}/permissions")
    @RequirePermission("user:manage")
    public Result<List<PermissionVO>> permissions(@PathVariable Long id) {
        return Result.ok(permissionAdminService.catalog(id));
    }

    /** 保存权限矩阵：整表覆盖，只做差量写入。 */
    @PutMapping("/{id}/permissions")
    @RequirePermission("user:manage")
    public Result<Map<String, Object>> grant(@PathVariable Long id,
                                             @RequestBody PermissionGrantRequest request) {
        List<String> codes = permissionAdminService.replace(requireLogin(), id, request.getCodes());
        return Result.ok(Map.of("id", id, "permissions", codes));
    }

    private LoginUser requireLogin() {
        LoginUser user = CurrentUser.get();
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
