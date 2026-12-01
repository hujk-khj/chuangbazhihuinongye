package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.service.AnalyticsService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 用户行为分析：汇总浏览与收藏记录，展示商品热度、品类偏好与活跃用户
 */
@Controller
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/analytics")
    public String analytics(Model model) {
        model.addAllAttributes(analyticsService.build());
        return "analytics";
    }
}
