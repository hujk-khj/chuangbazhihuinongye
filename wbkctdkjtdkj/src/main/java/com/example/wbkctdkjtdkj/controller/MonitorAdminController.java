package com.example.wbkctdkjtdkj.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 后台果园监控（仅最高管理员）
 * 当前为演示页面，后续接入真实摄像头后替换模拟数据即可
 */
@Controller
public class MonitorAdminController {

    @GetMapping("/monitor")
    public String monitor() {
        return "monitor";
    }
}
