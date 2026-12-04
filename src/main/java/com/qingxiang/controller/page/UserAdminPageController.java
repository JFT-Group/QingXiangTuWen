package com.qingxiang.controller.page;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.PageResult;
import com.qingxiang.service.PermissionAdminService;
import com.qingxiang.service.UserAdminService;
import com.qingxiang.vo.AdminUserVO;
import com.qingxiang.vo.PermissionVO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;

/**
 * 账号与权限管理页（审核者）：列表走服务端首屏渲染，后续动作由 admin-users.js 调 API 局部刷新。
 */
@Controller
public class UserAdminPageController {

    private static final int PAGE_SIZE = 20;

    private final UserAdminService userAdminService;
    private final PermissionAdminService permissionAdminService;

    public UserAdminPageController(UserAdminService userAdminService,
                                   PermissionAdminService permissionAdminService) {
        this.userAdminService = userAdminService;
        this.permissionAdminService = permissionAdminService;
    }

    @GetMapping("/admin/users")
    @RequirePermission("user:manage")
    public String users(@RequestParam(required = false) String keyword,
                        @RequestParam(required = false) String roleCode,
                        @RequestParam(required = false) String status,
                        @RequestParam(required = false, defaultValue = "1") Integer page,
                        HttpServletRequest request,
                        Model model) {
        PageResult<AdminUserVO> result = userAdminService.page(keyword, roleCode, status,
                page == null || page < 1 ? 1 : page, PAGE_SIZE);
        long pages = result.getSize() <= 0 ? 0 : (result.getTotal() + result.getSize() - 1) / result.getSize();
        model.addAttribute("users", result.getList());
        model.addAttribute("total", result.getTotal());
        model.addAttribute("page", result.getPage());
        model.addAttribute("pages", pages);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("roleCode", roleCode == null ? "" : roleCode);
        model.addAttribute("status", status == null ? "" : status);
        model.addAttribute("catalog", permissionAdminService.catalog(null));
        model.addAttribute("active", "users");
        PageSupport.common(model, request);
        return "admin-users";
    }
}
