package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.entity.AdoptedTree;
import com.example.wbkctdkjtdkj.entity.FertilizerRequest;
import com.example.wbkctdkjtdkj.repository.AdoptedTreeRepository;
import com.example.wbkctdkjtdkj.repository.FertilizerRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 果树缺肥求助业务
 * 农户巡园发现果树缺肥 -> 上报缺肥类型与建议肥料 -> 用户端收到提醒并购买
 */
@Service
public class FertilizerRequestService {

    /** 缺肥类型与推荐肥料的基础对应关系，农户端会据此自动带出建议肥料 */
    private static final Map<String, String> SUGGESTED_FERTILIZER = Map.of(
            "缺氮", "尿素（含氮 46%）",
            "缺磷", "过磷酸钙",
            "缺钾", "硫酸钾",
            "缺钙", "硝酸钙",
            "缺镁", "硫酸镁",
            "缺微量元素", "螯合微肥（硼锌铁）"
    );

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("M月d日 HH:mm");

    private final FertilizerRequestRepository requestRepository;
    private final AdoptedTreeRepository treeRepository;

    public FertilizerRequestService(FertilizerRequestRepository requestRepository,
                                    AdoptedTreeRepository treeRepository) {
        this.requestRepository = requestRepository;
        this.treeRepository = treeRepository;
    }

    /** 农户上报缺肥：指定果树、缺肥类型与建议肥料 */
    @Transactional
    public Map<String, Object> create(String treeKey, String farmerName,
                                      String deficitType, String fertilizerName, String note) {
        AdoptedTree tree = treeRepository.findByTreeKey(treeKey)
                .orElseThrow(() -> new IllegalArgumentException("果树不存在，请确认果树编号"));

        String farmer = trim(farmerName);
        if (!StringUtils.hasText(farmer)) {
            throw new IllegalArgumentException("请先登录农户账号");
        }
        if (farmer.length() > 50) {
            throw new IllegalArgumentException("农户昵称过长");
        }

        String deficit = trim(deficitType);
        if (!SUGGESTED_FERTILIZER.containsKey(deficit)) {
            throw new IllegalArgumentException("请选择缺肥类型");
        }

        String fertilizer = trim(fertilizerName);
        if (!StringUtils.hasText(fertilizer)) {
            fertilizer = SUGGESTED_FERTILIZER.get(deficit);
        }
        if (fertilizer.length() > 60) {
            throw new IllegalArgumentException("肥料名称请控制在 60 字以内");
        }

        String text = trim(note);
        if (text.length() > 200) {
            throw new IllegalArgumentException("说明请控制在 200 字以内");
        }

        if (requestRepository.existsByTreeKeyAndDeficitTypeAndStatus(
                treeKey, deficit, FertilizerRequest.STATUS_PENDING)) {
            throw new IllegalArgumentException("这棵树已有一条「" + deficit + "」待购买求助，请等用户购买后再上报");
        }

        FertilizerRequest request = new FertilizerRequest();
        request.setTreeKey(treeKey);
        request.setUserId(tree.getUserId());
        request.setUserName(tree.getOwnerName());
        request.setTreeName(tree.getName());
        request.setFarmerName(farmer);
        request.setDeficitType(deficit);
        request.setFertilizerName(fertilizer);
        request.setNote(text);
        request.setStatus(FertilizerRequest.STATUS_PENDING);
        request.setCreatedAt(LocalDateTime.now());
        requestRepository.save(request);
        return view(request);
    }

    /** 用户端：某棵树的缺肥提醒（校验果树归属） */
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

    /** 农户端：全部缺肥求助，按上报时间倒序 */
    public Map<String, Object> listAll() {
        List<Map<String, Object>> requests = requestRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::view)
                .toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", requests.size());
        data.put("pendingCount", requestRepository.countByStatus(FertilizerRequest.STATUS_PENDING));
        data.put("requests", requests);
        return data;
    }

    /** 用户购买肥料（模拟下单），求助状态变为已购买 */
    @Transactional
    public Map<String, Object> purchase(Long requestId, Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录后再购买");
        }
        FertilizerRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("求助不存在或已被删除"));
        if (!userId.equals(request.getUserId())) {
            throw new IllegalArgumentException("只能为本账号的果树购买肥料");
        }
        if (FertilizerRequest.STATUS_PURCHASED.equals(request.getStatus())) {
            throw new IllegalArgumentException("这单肥料已经购买过了");
        }
        request.setStatus(FertilizerRequest.STATUS_PURCHASED);
        request.setPurchasedAt(LocalDateTime.now());
        requestRepository.save(request);
        return view(request);
    }

    /** 求助视图，供小程序用户端与农户端共用 */
    private Map<String, Object> view(FertilizerRequest request) {
        boolean purchased = FertilizerRequest.STATUS_PURCHASED.equals(request.getStatus());
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", request.getId());
        view.put("treeKey", request.getTreeKey());
        view.put("treeName", request.getTreeName());
        view.put("userName", request.getUserName());
        view.put("farmerName", request.getFarmerName());
        view.put("deficitType", request.getDeficitType());
        view.put("fertilizerName", request.getFertilizerName());
        view.put("note", request.getNote());
        view.put("status", request.getStatus());
        view.put("purchased", purchased);
        view.put("statusText", purchased ? "用户已购买" : "待用户购买");
        view.put("timeText", request.getCreatedAt().format(TIME_FORMAT));
        view.put("purchasedText", request.getPurchasedAt() == null
                ? "" : request.getPurchasedAt().format(TIME_FORMAT));
        return view;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
