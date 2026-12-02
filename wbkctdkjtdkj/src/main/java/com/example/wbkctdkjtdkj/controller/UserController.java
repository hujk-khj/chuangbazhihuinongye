package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.entity.Role;
import com.example.wbkctdkjtdkj.entity.User;
import com.example.wbkctdkjtdkj.service.AppUserService;
import com.example.wbkctdkjtdkj.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * 用户管理（仅最高管理员可访问，拦截器见 RoleInterceptor）
 * 统一管理后台账号（最高管理员、经营商、农户）与小程序账号（农户、普通用户）
 */
@Controller
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final AppUserService appUserService;

    public UserController(UserService userService, AppUserService appUserService) {
        this.userService = userService;
        this.appUserService = appUserService;
    }

    @GetMapping
    public String list(Model model) {
        fillModel(model);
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
            fillModel(model);
            return "users";
        }
    }

    /** 删除后台账号 */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        User current = (User) session.getAttribute("loginUser");
        try {
            userService.deleteUser(id, current == null ? null : current.getId());
            redirectAttributes.addFlashAttribute("success", "后台账号已删除");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/users";
    }

    /** 通过小程序农户申请 */
    @PostMapping("/app-users/{id}/approve")
    public String approveAppUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            appUserService.approve(id);
            redirectAttributes.addFlashAttribute("success", "农户申请已通过，对方现在可以登录农户端");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/users";
    }

    /** 拒绝小程序农户申请 */
    @PostMapping("/app-users/{id}/reject")
    public String rejectAppUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            appUserService.reject(id);
            redirectAttributes.addFlashAttribute("success", "农户申请已拒绝");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/users";
    }

    /** 删除小程序账号（人员离场时无需知道对方密码） */
    @PostMapping("/app-users/{id}/delete")
    public String deleteAppUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            appUserService.delete(id);
            redirectAttributes.addFlashAttribute("success", "小程序账号已删除，对方将无法再登录");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/users";
    }

    private void fillModel(Model model) {
        List<AppUser> appUsers = appUserService.findAll();
        model.addAttribute("users", userService.findAll());
        model.addAttribute("roles", Role.values());
        model.addAttribute("appUsers", appUsers);
        model.addAttribute("pendingCount", appUsers.stream().filter(AppUser::isPending).count());
    }
}
