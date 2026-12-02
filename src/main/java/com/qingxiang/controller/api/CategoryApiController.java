package com.qingxiang.controller.api;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.CategorySaveRequest;
import com.qingxiang.dto.CategoryStatusRequest;
import com.qingxiang.dto.LoginUser;
import com.qingxiang.dto.Result;
import com.qingxiang.enums.ArticleStatus;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.service.CategoryService;
import com.qingxiang.util.CurrentUser;
import com.qingxiang.vo.CategoryTreeVO;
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

@RestController
@RequestMapping("/api/v1")
public class CategoryApiController {

    private final CategoryService categoryService;

    public CategoryApiController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/categories/tree")
    public Result<List<CategoryTreeVO>> tree(
            @RequestParam(required = false, defaultValue = "false") boolean includeDisabled) {
        if (includeDisabled) {
            LoginUser user = CurrentUser.get();
            if (user == null || !user.hasPermission("category:manage")) {
                throw new BusinessException(403, "无权限查看停用分类");
            }
        }
        return Result.ok(categoryService.tree(includeDisabled));
    }

    @PostMapping("/admin/categories")
    @RequirePermission("category:manage")
    public Result<CategoryTreeVO> create(@Valid @RequestBody CategorySaveRequest request) {
        return Result.ok(categoryService.create(request));
    }

    @PutMapping("/admin/categories/{id}")
    @RequirePermission("category:manage")
    public Result<CategoryTreeVO> update(@PathVariable Long id,
                                         @Valid @RequestBody CategorySaveRequest request) {
        return Result.ok(categoryService.update(id, request));
    }

    @PutMapping("/admin/categories/{id}/status")
    @RequirePermission("category:manage")
    public Result<Map<String, Object>> status(@PathVariable Long id,
                                              @Valid @RequestBody CategoryStatusRequest request) {
        categoryService.updateStatus(id, request.getStatus());
        return Result.ok(Map.of("id", id, "status", request.getStatus()));
    }

    @DeleteMapping("/admin/categories/{id}")
    @RequirePermission("category:manage")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }

    /** 同级上移/下移；页面拖拽或键盘操作都可复用。 */
    @PostMapping("/admin/categories/{id}/move")
    @RequirePermission("category:manage")
    public Result<Map<String, Object>> move(@PathVariable Long id,
                                            @RequestParam(defaultValue = "up") String direction) {
        boolean moved = categoryService.move(id, direction);
        return Result.ok(Map.of("id", id, "moved", moved));
    }
}
