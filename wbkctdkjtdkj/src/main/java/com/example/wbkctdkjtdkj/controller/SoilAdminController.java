package com.example.wbkctdkjtdkj.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 后台土壤监测（仅最高管理员）
 * 当前为演示页面，后续接入真实传感器后替换模拟数据即可
 */
@Controller
public class SoilAdminController {

    @GetMapping("/soil")
    public String soil() {
        return "soil";
    }
}
