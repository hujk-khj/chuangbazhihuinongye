package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.entity.User;
import com.example.wbkctdkjtdkj.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

/**
 * 登录 / 退出
 */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        // 已登录直接进入后台
        if (session.getAttribute("loginUser") != null) {
            return "redirect:/dashboard";
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session,
                        Model model) {
        Optional<User> user = userService.login(username, password);
        if (user.isEmpty()) {
            model.addAttribute("error", "用户名或密码错误");
            model.addAttribute("username", username);
            return "login";
        }
        // 登录成功，写入会话
        session.setAttribute("loginUser", user.get());
        return "redirect:/dashboard";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
