package com.qingxiang.controller.page;

import com.qingxiang.aspect.permission.RequirePermission;
import com.qingxiang.dto.ArticleQuery;
import com.qingxiang.service.CategoryService;
import com.qingxiang.service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;

@Controller
public class AdminPageController {

    private final ReviewService reviewService;
    private final CategoryService categoryService;

    public AdminPageController(ReviewService reviewService, CategoryService categoryService) {
        this.reviewService = reviewService;
        this.categoryService = categoryService;
    }

    @GetMapping("/admin")
    public String index() {
        return "redirect:/admin/reviews";
    }

    @GetMapping("/admin/reviews")
    @RequirePermission("article:review")
    public String reviews(@RequestParam(required = false) Long id,
                          @RequestParam(required = false) String keyword,
                          @RequestParam(required = false) Long categoryId,
                          @RequestParam(required = false, defaultValue = "1") Integer page,
                          HttpServletRequest request,
                          Model model) {
        ArticleQuery query = new ArticleQuery();
        query.setKeyword(keyword);
        query.setCategoryId(categoryId);
        query.setPage(page == null || page < 1 ? 1 : page);
        query.setSize(30);
        var queue = reviewService.queue(query);
        long size = queue.getSize();
        long pages = size <= 0 ? 0 : (queue.getTotal() + size - 1) / size;
        if (pages > 0 && queue.getPage() > pages) {
            query.setPage((int) pages);
            queue = reviewService.queue(query);
        }
        model.addAttribute("queue", queue);
        model.addAttribute("page", queue.getPage());
        model.addAttribute("pages", pages);
        java.util.List<com.qingxiang.vo.CategoryTreeVO> options = new java.util.ArrayList<>();
        flatten(categoryService.tree(true), options);
        model.addAttribute("categoryOptions", options);
        model.addAttribute("selectedId", id);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("active", "reviews");
        PageSupport.common(model, request);
        return "admin-reviews";
    }

    @GetMapping("/admin/categories")
    @RequirePermission("category:manage")
    public String categories(HttpServletRequest request, Model model) {
        model.addAttribute("tree", categoryService.tree(true));
        java.util.List<com.qingxiang.vo.CategoryTreeVO> rows = new java.util.ArrayList<>();
        flatten(categoryService.tree(true), rows);
        model.addAttribute("rows", rows);
        model.addAttribute("active", "categories");
        PageSupport.common(model, request);
        return "admin-categories";
    }

    private void flatten(java.util.List<com.qingxiang.vo.CategoryTreeVO> nodes,
                         java.util.List<com.qingxiang.vo.CategoryTreeVO> target) {
        for (com.qingxiang.vo.CategoryTreeVO node : nodes) {
            target.add(node);
            flatten(node.getChildren(), target);
        }
    }
}
