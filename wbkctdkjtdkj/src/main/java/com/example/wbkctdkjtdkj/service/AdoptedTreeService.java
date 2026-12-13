package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.dto.TreeAdoptForm;
import com.example.wbkctdkjtdkj.dto.TreeLogForm;
import com.example.wbkctdkjtdkj.entity.AdoptedTree;
import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.entity.TreeLog;
import com.example.wbkctdkjtdkj.repository.AdoptedTreeRepository;
import com.example.wbkctdkjtdkj.repository.AppUserRepository;
import com.example.wbkctdkjtdkj.repository.TreeLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 果树领养业务
 * 负责领养果树、查询果园、记录每一次照料行动并计算果树成长阶段
 */
@Service
public class AdoptedTreeService {

    /** 动作名称，与小程序端六个照料按钮一一对应 */
    private static final Map<String, String> ACTION_NAMES = Map.of(
            "WATER", "浇水",
            "FERTILIZE", "施肥",
            "WEED", "除草",
            "PRUNE", "修剪",
            "PHOTO", "拍照",
            "HARVEST", "采摘"
    );

    /** 动作字形，用于小程序时间线图标 */
    private static final Map<String, String> ACTION_GLYPHS = Map.of(
            "WATER", "水",
            "FERTILIZE", "肥",
            "WEED", "草",
            "PRUNE", "剪",
            "PHOTO", "拍",
            "HARVEST", "收"
    );

    /** 动作主题色，对应小程序时间线徽标配色 */
    private static final Map<String, String> ACTION_THEMES = Map.of(
            "WATER", "water",
            "FERTILIZE", "fertilize",
            "WEED", "weed",
            "PRUNE", "prune",
            "PHOTO", "photo",
            "HARVEST", "harvest"
    );

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy年M月d日");
    private static final DateTimeFormatter LOG_TIME_FORMAT = DateTimeFormatter.ofPattern("M月d日 HH:mm");

    private final AdoptedTreeRepository treeRepository;
    private final TreeLogRepository logRepository;
    private final AppUserRepository appUserRepository;
    private final TreeCareRequestService careRequestService;

    public AdoptedTreeService(AdoptedTreeRepository treeRepository,
                              TreeLogRepository logRepository,
                              AppUserRepository appUserRepository,
                              TreeCareRequestService careRequestService) {
        this.treeRepository = treeRepository;
        this.logRepository = logRepository;
        this.appUserRepository = appUserRepository;
        this.careRequestService = careRequestService;
    }

    /** 领养一棵果树 */
    @Transactional
    public Map<String, Object> adopt(TreeAdoptForm form) {
        AppUser user = requireUser(form.getUserId());

        String name = trim(form.getName());
        if (!StringUtils.hasText(name)) {
            name = "我的小猕";
        }
        if (name.length() > 20) {
            throw new IllegalArgumentException("果树名字请控制在 20 个字以内");
        }

        String variety = trim(form.getVariety());
        if (!StringUtils.hasText(variety)) {
            variety = "徐香";
        }
        if (variety.length() > 20) {
            throw new IllegalArgumentException("品种名称过长");
        }

        AdoptedTree tree = new AdoptedTree();
        tree.setTreeKey(generateTreeKey());
        tree.setUserId(user.getId());
        tree.setOwnerName(StringUtils.hasText(form.getUsername()) ? form.getUsername() : user.getUsername());
        tree.setName(name);
        tree.setVariety(variety);
        tree.setPlotNo(nextPlotNo());
        tree.setAdoptDate(LocalDateTime.now());
        treeRepository.save(tree);
        return treeView(tree);
    }

    /** 我的果园列表 */
    public List<Map<String, Object>> list(Long userId) {
        requireUser(userId);
        return treeRepository.findByUserIdOrderByAdoptDateDesc(userId).stream()
                .map(this::treeView)
                .toList();
    }

    /** 农户端：全部果树基础信息，用于上岗巡园时选择果树上报缺肥 */
    public List<Map<String, Object>> listAllForFarmer() {
        return treeRepository.findAll().stream()
                .sorted((a, b) -> b.getAdoptDate().compareTo(a.getAdoptDate()))
                .map(tree -> {
                    Map<String, Object> view = new LinkedHashMap<>();
                    view.put("treeKey", tree.getTreeKey());
                    view.put("name", tree.getName());
                    view.put("variety", tree.getVariety());
                    view.put("plotNo", tree.getPlotNo());
                    view.put("ownerName", tree.getOwnerName());
                    view.put("label", tree.getName() + " · " + tree.getPlotNo() + " · " + tree.getOwnerName());
                    return view;
                })
                .toList();
    }

    /** 果树详情 + 全部成长记录 */
    public Map<String, Object> detail(String treeKey, Long userId) {
        AdoptedTree tree = requireOwnedTree(treeKey, userId);
        Map<String, Object> view = treeView(tree);
        view.put("logs", logRepository.findByTreeKeyOrderByCreatedAtDesc(treeKey).stream()
                .map(log -> logView(tree, log))
                .toList());
        return view;
    }

    /** 记录一次行动，同时刷新成长阶段 */
    @Transactional
    public Map<String, Object> addLog(String treeKey, TreeLogForm form) {
        AdoptedTree tree = requireOwnedTree(treeKey, form.getUserId());
        String action = trim(form.getAction());
        if (!ACTION_NAMES.containsKey(action)) {
            throw new IllegalArgumentException("未知的照料动作");
        }

        String content = trim(form.getContent());
        if (content.length() > 500) {
            throw new IllegalArgumentException("说明请控制在 500 字以内");
        }
        if (!StringUtils.hasText(content)) {
            content = "完成了" + ACTION_NAMES.get(action) + "照料";
        }

        List<String> images = new ArrayList<>();
        if (form.getImages() != null) {
            for (String image : form.getImages()) {
                if (StringUtils.hasText(image) && images.size() < 6) {
                    images.add(image.trim());
                }
            }
        }

        TreeLog log = new TreeLog();
        log.setTreeKey(treeKey);
        log.setAction(action);
        log.setContent(content);
        log.setImages(String.join(",", images));
        log.setCreatedAt(LocalDateTime.now());
        logRepository.save(log);

        // 用户每完成一次照料，自动把任务同步给农户端；农户 24 小时内补拍现场视频回传
        Map<String, Object> careTask = careRequestService.createAfterUserAction(
                treeKey, form.getUserId(), action, log.getContent());

        Map<String, Object> view = logView(tree, log);
        Map<String, Object> stage = stageOf(tree);
        view.put("stage", stage.get("name"));
        view.put("stageIndex", stage.get("index"));
        view.put("careTaskCreated", careTask != null);
        view.put("careTask", careTask);
        return view;
    }

    /** 果树摘要信息 */
    private Map<String, Object> treeView(AdoptedTree tree) {
        Map<String, Object> stage = stageOf(tree);
        long logCount = logRepository.countByTreeKey(tree.getTreeKey());
        LocalDateTime lastTime = logRepository.findFirstByTreeKeyOrderByCreatedAtDesc(tree.getTreeKey())
                .map(TreeLog::getCreatedAt)
                .orElse(tree.getAdoptDate());

        Map<String, Object> view = new LinkedHashMap<>();
        view.put("treeKey", tree.getTreeKey());
        view.put("name", tree.getName());
        view.put("variety", tree.getVariety());
        view.put("plotNo", tree.getPlotNo());
        view.put("ownerName", tree.getOwnerName());
        view.put("adoptDateText", tree.getAdoptDate().format(DATE_FORMAT));
        view.put("days", daysOf(tree));
        view.put("stage", stage.get("name"));
        view.put("stageIndex", stage.get("index"));
        view.put("stageImage", stage.get("image"));
        view.put("status", stage.get("status"));
        view.put("logCount", logCount);
        view.put("lastAction", lastTime.format(LOG_TIME_FORMAT));
        return view;
    }

    /** 单条成长记录 */
    private Map<String, Object> logView(AdoptedTree tree, TreeLog log) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", log.getId());
        view.put("action", log.getAction());
        view.put("actionName", ACTION_NAMES.getOrDefault(log.getAction(), "照料"));
        view.put("glyph", ACTION_GLYPHS.getOrDefault(log.getAction(), "记"));
        view.put("actionTheme", ACTION_THEMES.getOrDefault(log.getAction(), "water"));
        view.put("content", log.getContent());
        view.put("images", splitImages(log.getImages()));
        view.put("videoUrl", StringUtils.hasText(log.getVideo())
                ? ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/video/")
                        .path(log.getVideo())
                        .toUriString()
                : "");
        view.put("timeText", log.getCreatedAt().format(LOG_TIME_FORMAT));
        view.put("dayText", "第 " + daysBetween(tree.getAdoptDate(), log.getCreatedAt()) + " 天");
        return view;
    }

    /** 图片文件名转完整访问地址 */
    private List<String> splitImages(String images) {
        List<String> urls = new ArrayList<>();
        if (!StringUtils.hasText(images)) {
            return urls;
        }
        for (String name : images.split(",")) {
            if (!StringUtils.hasText(name)) {
                continue;
            }
            urls.add(ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/image/")
                    .path(name.trim())
                    .toUriString());
        }
        return urls;
    }

    /**
     * 按累计照料次数推进成龄果树的物候阶段：
     * 0-2 落叶期，3-5 长叶期，6-8 开花期，9-11 结果期，12 次以上成熟期；采摘后为已收获
     * 果树从成龄树开始，不再经历幼苗阶段
     */
    private Map<String, Object> stageOf(AdoptedTree tree) {
        boolean harvested = logRepository.existsByTreeKeyAndAction(tree.getTreeKey(), "HARVEST");
        long count = logRepository.countByTreeKey(tree.getTreeKey());

        Map<String, Object> stage = new LinkedHashMap<>();
        if (harvested) {
            stage.put("name", "已收获");
            stage.put("index", 5);
            stage.put("image", 5);
            stage.put("status", "HARVESTED");
        } else if (count >= 12) {
            stage.put("name", "成熟期");
            stage.put("index", 4);
            stage.put("image", 5);
            stage.put("status", "GROWING");
        } else if (count >= 9) {
            stage.put("name", "结果期");
            stage.put("index", 3);
            stage.put("image", 4);
            stage.put("status", "GROWING");
        } else if (count >= 6) {
            stage.put("name", "开花期");
            stage.put("index", 2);
            stage.put("image", 3);
            stage.put("status", "GROWING");
        } else if (count >= 3) {
            stage.put("name", "长叶期");
            stage.put("index", 1);
            stage.put("image", 2);
            stage.put("status", "GROWING");
        } else {
            stage.put("name", "落叶期");
            stage.put("index", 0);
            stage.put("image", 6);
            stage.put("status", "GROWING");
        }
        return stage;
    }

    /** 领养天数，当天算第 1 天 */
    private long daysOf(AdoptedTree tree) {
        return daysBetween(tree.getAdoptDate(), LocalDateTime.now());
    }

    private long daysBetween(LocalDateTime from, LocalDateTime to) {
        long days = ChronoUnit.DAYS.between(from.toLocalDate(), to.toLocalDate()) + 1;
        return Math.max(1, days);
    }

    /** 生成不重复的果树编号 */
    private String generateTreeKey() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        for (int i = 0; i < 20; i++) {
            String suffix = Integer.toHexString(ThreadLocalRandom.current().nextInt(0x10000, 0xFFFFF))
                    .toUpperCase();
            String key = "TREE-" + date + "-" + suffix;
            if (!treeRepository.existsByTreeKey(key)) {
                return key;
            }
        }
        throw new IllegalStateException("果树编号生成失败，请稍后重试");
    }

    /** 依次分配地块编号，如 A-01 区 06 号 */
    private String nextPlotNo() {
        long seq = treeRepository.count() + 1;
        return "A-" + String.format("%02d", (seq - 1) % 9 + 1)
                + " 区 " + String.format("%02d", (seq - 1) % 30 + 1) + " 号";
    }

    private AppUser requireUser(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录后再操作");
        }
        return appUserRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("账号不存在，请重新登录"));
    }

    private AdoptedTree requireOwnedTree(String treeKey, Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录后再操作");
        }
        return treeRepository.findByTreeKeyAndUserId(treeKey, userId)
                .orElseThrow(() -> new IllegalArgumentException("果树不存在或不属于当前账号"));
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
