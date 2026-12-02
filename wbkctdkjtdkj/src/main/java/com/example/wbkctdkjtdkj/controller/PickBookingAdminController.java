package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.service.PickBookingService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Map;

/**
 * 后台预约采摘管理（最高管理员 / 经营商）
 * 入园人数管控 + 预约明细 + 错峰建议
 */
@Controller
@RequestMapping("/pick-bookings")
public class PickBookingAdminController {

    private final PickBookingService pickBookingService;

    public PickBookingAdminController(PickBookingService pickBookingService) {
        this.pickBookingService = pickBookingService;
    }

    @GetMapping
    public String index(Model model) {
        Map<String, Object> dashboard = pickBookingService.dashboard();
        model.addAttribute("bookings", pickBookingService.allBookings());
        model.addAttribute("days", dashboard.get("days"));
        model.addAttribute("stats", dashboard.get("stats"));
        model.addAttribute("recommendations", dashboard.get("recommendations"));
        model.addAttribute("todayIso", LocalDate.now().toString());
        return "pick-bookings";
    }

    /** 设置某天全天入园总人数，或闭园 */
    @PostMapping("/capacity")
    public String saveCapacity(@RequestParam String date,
                               @RequestParam(defaultValue = "20") int dailyLimit,
                               @RequestParam(defaultValue = "false") boolean closed,
                               RedirectAttributes redirectAttributes) {
        try {
            pickBookingService.saveCapacity(date, dailyLimit, closed);
            redirectAttributes.addFlashAttribute("success", "全天入园人数已更新：" + date);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/pick-bookings";
    }

    /** 后台取消用户的预约 */
    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            pickBookingService.cancelByAdmin(id);
            redirectAttributes.addFlashAttribute("success", "预约已取消，名额已释放");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/pick-bookings";
    }
}
