package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.entity.Role;
import com.example.wbkctdkjtdkj.entity.User;
import com.example.wbkctdkjtdkj.service.AnalyticsService;
import com.example.wbkctdkjtdkj.service.TraceService;
import com.example.wbkctdkjtdkj.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台首页 / 工作台
 * 按角色展示不同的待办、指标与快捷入口
 */
@Controller
public class DashboardController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy年M月d日");

    private static final String[] WEEK_NAMES = {
            "星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"
    };

    private final TraceService traceService;
    private final UserService userService;
    private final AnalyticsService analyticsService;

    public DashboardController(TraceService traceService,
                               UserService userService,
                               AnalyticsService analyticsService) {
        this.traceService = traceService;
        this.userService = userService;
        this.analyticsService = analyticsService;
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String denied,
                            HttpSession session,
                            Model model) {
        User loginUser = (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            return "redirect:/login";
        }
        Role role = loginUser.getRole();

        long traceCount = traceService.count();
        long todoCount = traceService.countTodo(role);
        long pendingCount = traceService.countPending();
        long codeGeneratedCount = traceService.countCodeGenerated();
        long codePendingCount = traceService.countCodePending();

        Map<String, Object> analytics = analyticsService.build();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> productStats = (List<Map<String, Object>>) analytics.get("productStats");

        model.addAttribute("loginUser", loginUser);
        model.addAttribute("traceCount", traceCount);
        model.addAttribute("userCount", userService.count());
        model.addAttribute("recentRecords", traceService.findRecent());
        model.addAttribute("analytics", analytics);
        model.addAttribute("topProducts", productStats.stream().limit(3).toList());
        model.addAttribute("kpis", buildKpis(loginUser, analytics, traceCount, todoCount,
                pendingCount, codeGeneratedCount, codePendingCount));
        model.addAttribute("todoRecords", traceService.findTodo(role, 5));
        model.addAttribute("pendingRecords", traceService.findPending(5));
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("roleTip", roleTip(role, todoCount, pendingCount));
        model.addAttribute("tipLink", role.canViewAnalytics() ? "/analytics" : "/traces");
        model.addAttribute("tipLinkText", role.canViewAnalytics() ? "查看完整分析 →" : "去处理 →");
        model.addAttribute("roleSteps", roleSteps(role));
        model.addAttribute("greeting", greetingOf(LocalTime.now().getHour()));
        LocalDate today = LocalDate.now();
        model.addAttribute("todayText", today.format(DATE_FORMAT) + " "
                + WEEK_NAMES[today.getDayOfWeek().getValue() - 1]);

        if (denied != null) {
            model.addAttribute("error", "您当前的角色无权访问该功能");
        }
        return "dashboard";
    }

    /** 按角色生成首页指标卡 */
    private List<Map<String, Object>> buildKpis(User user, Map<String, Object> analytics,
                                                long traceCount, long todoCount, long pendingCount,
                                                long codeGeneratedCount, long codePendingCount) {
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) analytics.get("summary");

        List<Map<String, Object>> kpis = new ArrayList<>();
        if (user.isAuditor()) {
            kpis.add(kpi("档", "溯源档案", traceCount, "条产品溯源信息", "/traces", false));
            kpis.add(kpi("审", "待审核", pendingCount, "条记录等待复核", "/traces", true));
            kpis.add(kpi("览", "累计浏览", summary.get("totalBrowse"), "次商品详情点击", "/analytics", false));
            kpis.add(kpi("购", "累计购买", summary.get("totalPurchase"),
                    "购买转化率 " + summary.get("purchaseRate") + "%", "/analytics", false));
            return kpis;
        }

        String todoLabel;
        String doneLabel;
        switch (user.getRole()) {
            case FARMER -> {
                todoLabel = "待填田间";
                doneLabel = "已填田间";
            }
            case OPERATOR -> {
                todoLabel = "待办经营";
                doneLabel = "已完成经营";
            }
            default -> {
                todoLabel = "待处理";
                doneLabel = "已完成";
            }
        }
        long doneCount = Math.max(0, traceCount - todoCount);
        kpis.add(kpi("档", "溯源档案", traceCount, "条产品溯源信息", "/traces", false));
        kpis.add(kpi("待", todoLabel, todoCount, "条记录等待处理", "/traces", true));
        kpis.add(kpi("成", doneLabel, doneCount, "条记录已完成", "/traces", false));
        // 第四项按角色区分：农户看已生成溯源码，销售端看待生成溯源码
        if (user.getRole() == Role.FARMER) {
            kpis.add(kpi("码", "已生成溯源码", codeGeneratedCount,
                    "条可直接贴标销售", "/traces", false));
        } else {
            kpis.add(kpi("码", "待生成溯源码", codePendingCount,
                    "条等待销售端赋码", "/traces", true));
        }
        return kpis;
    }

    private Map<String, Object> kpi(String icon, String label, Object value,
                                    String hint, String href, boolean gold) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("icon", icon);
        item.put("label", label);
        item.put("value", value);
        item.put("hint", hint);
        item.put("href", href);
        item.put("gold", gold);
        return item;
    }

    /** 首页角色提示文案 */
    private String roleTip(Role role, long todoCount, long pendingCount) {
        return switch (role) {
            case SUPER_ADMIN -> "您是最高管理员，可处理全部环节并审核记录；当前有 " + pendingCount + " 条等待审核。";
            case FARMER -> "您是农户，负责新增溯源并填写种植、施肥、管护、采摘；当前有 " + todoCount + " 条待填写。";
            case OPERATOR -> "您是销售端，负责生成溯源码、商品上架与销售分析，以及包装、质检报告、田仓发货；当前有 " + todoCount + " 条待完善。";
        };
    }

    /** 农户、销售端首页展示各自的工作流程 */
    private List<Map<String, Object>> roleSteps(Role role) {
        List<Map<String, Object>> steps = new ArrayList<>();
        if (role == Role.FARMER) {
            steps.add(step("01", "新增溯源", "录入产品名称与基础信息"));
            steps.add(step("02", "填写田间记录", "种植、施肥、管护、采摘"));
            steps.add(step("03", "等待生成溯源码", "销售端生成后即可贴标"));
        } else if (role == Role.OPERATOR) {
            steps.add(step("01", "确认田间信息", "农户填完种植、施肥、采摘"));
            steps.add(step("02", "生成溯源码", "用于产品贴标销售"));
            steps.add(step("03", "补录经营环节", "包装、质检报告、田仓发货"));
        }
        return steps;
    }

    private Map<String, Object> step(String no, String title, String desc) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("no", no);
        item.put("title", title);
        item.put("desc", desc);
        return item;
    }

    /** 根据当前小时返回问候语 */
    private String greetingOf(int hour) {
        if (hour < 6) {
            return "夜深了";
        }
        if (hour < 9) {
            return "早上好";
        }
        if (hour < 12) {
            return "上午好";
        }
        if (hour < 14) {
            return "中午好";
        }
        if (hour < 18) {
            return "下午好";
        }
        return "晚上好";
    }
}
