package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.entity.Role;
import com.example.wbkctdkjtdkj.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 用户管理（仅最高管理员可访问，拦截器见 RoleInterceptor）
 */
@Controller
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.findAll());
        model.addAttribute("roles", Role.values());
        return "users";
    }

    @PostMapping
    public String create(@RequestParam String username,
                         @RequestParam String password,
                         @RequestParam(defaultValue = "FARMER") String role,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        try {
            userService.createUser(username, password, role);
            redirectAttributes.addFlashAttribute("success", "用户创建成功：" + username.trim());
            return "redirect:/users";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("users", userService.findAll());
            model.addAttribute("roles", Role.values());
            return "users";
        }
    }
}
