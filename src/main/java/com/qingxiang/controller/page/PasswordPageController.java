package com.qingxiang.controller.page;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpServletRequest;

/**
 * 修改密码页：账号中心的子页面，按「任务页」规范用返回、不显侧栏。
 */
@Controller
public class PasswordPageController {

    @GetMapping("/me/password")
    public String password(HttpServletRequest request, Model model) {
        PageSupport.common(model, request);
        return "me-password";
    }
}
