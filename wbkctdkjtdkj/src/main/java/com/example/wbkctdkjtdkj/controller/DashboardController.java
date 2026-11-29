package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.service.TraceService;
import com.example.wbkctdkjtdkj.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 后台首页 / 数据概览
 */
@Controller
public class DashboardController {

    private final TraceService traceService;
    private final UserService userService;

    public DashboardController(TraceService traceService, UserService userService) {
        this.traceService = traceService;
        this.userService = userService;
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String denied, Model model) {
        model.addAttribute("traceCount", traceService.count());
        model.addAttribute("userCount", userService.count());
        model.addAttribute("recentRecords", traceService.findRecent());
        if (denied != null) {
            model.addAttribute("error", "仅管理员可以访问用户管理");
        }
        return "dashboard";
    }
}
