package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.AdoptedTree;
import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.entity.TreeCareRequest;
import com.example.wbkctdkjtdkj.entity.TreeLog;
import com.example.wbkctdkjtdkj.repository.AdoptedTreeRepository;
import com.example.wbkctdkjtdkj.repository.AppUserRepository;
import com.example.wbkctdkjtdkj.repository.TreeCareRequestRepository;
import com.example.wbkctdkjtdkj.repository.TreeLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 照料委托业务
 * 用户发起照料委托（浇水 / 施肥 / 除草 / 修剪 / 拍照，采摘不委托）-> 农户端收到待办
 * 农户上传现场视频完成 -> 视频回传用户端
 * 完成时同步写入果树成长记录（TreeLog.video），时间线上也能看到这段视频
 */
@Service
public class TreeCareRequestService {

    /** 委托支持的动作，与用户端委托弹层一致 */
    private static final Map<String, String> ACTION_NAMES = Map.of(
            "WATER", "浇水",
            "FERTILIZE", "施肥",
            "WEED", "除草",
            "PRUNE", "修剪",
            "PHOTO", "拍照",
            "HARVEST", "采摘"
    );

    private static final Map<String, String> ACTION_GLYPHS = Map.of(
            "WATER", "水",
            "FERTILIZE", "肥",
            "WEED", "草",
            "PRUNE", "剪",
            "PHOTO", "拍",
            "HARVEST", "收"
    );

    private static final Map<String, String> ACTION_THEMES = Map.of(
            "WATER", "water",
            "FERTILIZE", "fertilize",
            "WEED", "weed",
            "PRUNE", "prune",
            "PHOTO", "photo",
            "HARVEST", "harvest"
    );

    /** 可委托给农户的事项：除采摘外的全部照料动作 */
    private static final Set<String> DELEGATABLE_ACTIONS =
            Set.of("WATER", "FERTILIZE", "WEED", "PRUNE", "PHOTO");

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("M月d日 HH:mm");

    private final TreeCareRequestRepository requestRepository;
    private final AdoptedTreeRepository treeRepository;
    private final TreeLogRepository logRepository;
    private final AppUserRepository appUserRepository;

    public TreeCareRequestService(TreeCareRequestRepository requestRepository,
                                  AdoptedTreeRepository treeRepository,
                                  TreeLogRepository logRepository,
                                  AppUserRepository appUserRepository) {
        this.requestRepository = requestRepository;
        this.treeRepository = treeRepository;
        this.logRepository = logRepository;
        this.appUserRepository = appUserRepository;
    }

    /** 用户发起照料委托 */
    @Transactional
    public Map<String, Object> create(String treeKey, Long userId, String action, String note) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录后再委托");
        }
        if (!DELEGATABLE_ACTIONS.contains(action)) {
            throw new IllegalArgumentException("仅支持委托浇水、施肥、除草、修剪、拍照");
        }

        AdoptedTree tree = treeRepository.findByTreeKeyAndUserId(treeKey, userId)
                .orElseThrow(() -> new IllegalArgumentException("果树不存在或不属于当前账号"));

        if (requestRepository.existsByTreeKeyAndActionAndStatus(
                treeKey, action, TreeCareRequest.STATUS_PENDING)) {
            throw new IllegalArgumentException("「" + ACTION_NAMES.get(action) + "」委托正在等待农户处理，请耐心等待");
        }

        String text = trim(note);
        if (text.length() > 200) {
            throw new IllegalArgumentException("备注请控制在 200 字以内");
        }

        AppUser user = appUserRepository.findById(userId).orElse(null);

        TreeCareRequest request = new TreeCareRequest();
        request.setTreeKey(treeKey);
        request.setUserId(userId);
        request.setUserName(user == null ? "用户" : user.getUsername());
        request.setTreeName(tree.getName());
        request.setAction(action);
        request.setNote(text);
        request.setStatus(TreeCareRequest.STATUS_PENDING);
        request.setCreatedAt(LocalDateTime.now());
        requestRepository.save(request);
        return view(request);
    }

    /**
     * 用户完成一次照料后，自动生成一笔农户协同任务
     * 农户端会立即收到，需在 24 小时内补拍现场视频回传；同类待处理任务已存在时不再重复生成
     */
    @Transactional
    public Map<String, Object> createAfterUserAction(String treeKey, Long userId, String action, String userNote) {
        if (userId == null || !DELEGATABLE_ACTIONS.contains(action)) {
            return null;
        }
        AdoptedTree tree = treeRepository.findByTreeKeyAndUserId(treeKey, userId).orElse(null);
        if (tree == null) {
            return null;
        }
        if (requestRepository.existsByTreeKeyAndActionAndStatus(
                treeKey, action, TreeCareRequest.STATUS_PENDING)) {
            return null;
        }
        AppUser user = appUserRepository.findById(userId).orElse(null);
        String note = userNote == null ? "" : userNote.trim();
        if (note.length() > 100) {
            note = note.substring(0, 100);
        }

        TreeCareRequest request = new TreeCareRequest();
        request.setTreeKey(treeKey);
        request.setUserId(userId);
        request.setUserName(user == null ? "用户" : user.getUsername());
        request.setTreeName(tree.getName());
        request.setAction(action);
        // 用户填写的照料细节随任务一起带给农户，农户回传视频后再反馈给用户
        request.setNote(note);
        request.setStatus(TreeCareRequest.STATUS_PENDING);
        request.setCreatedAt(LocalDateTime.now());
        requestRepository.save(request);
        return view(request);
    }

    /** 某棵树的委托列表（用户端果树档案页展示） */
    public List<Map<String, Object>> listByTree(String treeKey, Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录后查看");
        }
        treeRepository.findByTreeKeyAndUserId(treeKey, userId)
                .orElseThrow(() -> new IllegalArgumentException("果树不存在或不属于当前账号"));
        return requestRepository.findByTreeKeyOrderByCreatedAtDesc(treeKey).stream()
                .map(this::view)
                .toList();
    }

    /** 农户端：待处理委托列表 */
    public Map<String, Object> pendingList() {
        List<Map<String, Object>> requests = requestRepository
                .findByStatusOrderByCreatedAtDesc(TreeCareRequest.STATUS_PENDING).stream()
                .map(this::view)
                .toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", requests.size());
        data.put("requests", requests);
        return data;
    }

    /** 农户端：最近已完成的委托（含视频） */
    public Map<String, Object> doneList() {
        List<Map<String, Object>> requests = requestRepository
                .findTop50ByStatusOrderByDoneAtDesc(TreeCareRequest.STATUS_DONE).stream()
                .map(this::view)
                .toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", requestRepository.countByStatus(TreeCareRequest.STATUS_DONE));
        data.put("requests", requests);
        return data;
    }

    /** 后台：全部照料委托（待处理 + 已完成），按提交时间倒序 */
    public List<Map<String, Object>> allList() {
        return requestRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::view)
                .toList();
    }

    /** 农户上传视频完成委托，视频同时写入成长记录 */
    @Transactional
    public Map<String, Object> complete(Long requestId, String videoFile, String replyNote) {
        TreeCareRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("委托不存在或已被删除"));
        if (!TreeCareRequest.STATUS_PENDING.equals(request.getStatus())) {
            throw new IllegalArgumentException("该委托已完成，请勿重复处理");
        }
        if (!StringUtils.hasText(videoFile)) {
            throw new IllegalArgumentException("请上传现场视频");
        }

        String reply = trim(replyNote);
        if (reply.length() > 200) {
            throw new IllegalArgumentException("处理说明请控制在 200 字以内");
        }

        request.setStatus(TreeCareRequest.STATUS_DONE);
        request.setVideoFile(videoFile);
        request.setReplyNote(reply);
        request.setDoneAt(LocalDateTime.now());
        requestRepository.save(request);

        // 同步写一条成长记录，让用户在时间线上也能看到这次照料与视频
        String action = request.getAction();
        String actionName = ACTION_NAMES.getOrDefault(action, "照料");
        TreeLog log = new TreeLog();
        log.setTreeKey(request.getTreeKey());
        log.setAction(action);
        log.setContent(StringUtils.hasText(reply)
                ? "农户已按委托完成" + actionName + "：" + reply
                : "农户已按委托完成" + actionName);
        log.setVideo(videoFile);
        log.setCreatedAt(LocalDateTime.now());
        logRepository.save(log);

        return view(request);
    }

    /** 委托视图，videoUrl 供小程序 video 组件直接播放 */
    private Map<String, Object> view(TreeCareRequest request) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", request.getId());
        view.put("treeKey", request.getTreeKey());
        view.put("treeName", request.getTreeName());
        view.put("userName", request.getUserName());
        view.put("action", request.getAction());
        view.put("actionName", ACTION_NAMES.getOrDefault(request.getAction(), "照料"));
        view.put("glyph", ACTION_GLYPHS.getOrDefault(request.getAction(), "托"));
        view.put("theme", ACTION_THEMES.getOrDefault(request.getAction(), "fertilize"));
        view.put("note", request.getNote());
        view.put("status", request.getStatus());
        view.put("done", TreeCareRequest.STATUS_DONE.equals(request.getStatus()));
        view.put("replyNote", request.getReplyNote());
        view.put("videoUrl", StringUtils.hasText(request.getVideoFile())
                ? ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/video/")
                        .path(request.getVideoFile())
                        .toUriString()
                : "");
        view.put("timeText", request.getCreatedAt().format(TIME_FORMAT));
        view.put("doneTimeText", request.getDoneAt() == null ? "" : request.getDoneAt().format(TIME_FORMAT));

        // 农户需在收到任务后 24 小时内回传现场视频
        LocalDateTime deadline = request.getCreatedAt().plusHours(24);
        view.put("deadlineText", deadline.format(TIME_FORMAT));
        boolean done = TreeCareRequest.STATUS_DONE.equals(request.getStatus());
        long remainMinutes = Duration.between(LocalDateTime.now(), deadline).toMinutes();
        if (done) {
            view.put("expired", false);
            view.put("remainText", "");
        } else if (remainMinutes <= 0) {
            view.put("expired", true);
            view.put("remainText", "已超时");
        } else {
            view.put("expired", false);
            view.put("remainText", remainMinutes >= 60
                    ? "剩余 " + (remainMinutes / 60) + " 小时"
                    : "剩余 " + Math.max(remainMinutes, 1) + " 分钟");
        }
        return view;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
