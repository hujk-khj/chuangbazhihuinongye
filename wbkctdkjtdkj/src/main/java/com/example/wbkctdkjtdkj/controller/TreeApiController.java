package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.TreeAdoptForm;
import com.example.wbkctdkjtdkj.dto.TreeLogForm;
import com.example.wbkctdkjtdkj.service.AdoptedTreeService;
import com.example.wbkctdkjtdkj.service.FertilizerRequestService;
import com.example.wbkctdkjtdkj.service.FileStorageService;
import com.example.wbkctdkjtdkj.service.TreeCareRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序果树领养接口（无需登录态，按 app_user.id 区分用户）
 * POST /api/tree/adopt              领养果树
 * GET  /api/tree/list               我的果园
 * GET  /api/tree/{treeKey}          果树详情 + 成长记录
 * POST /api/tree/{treeKey}/log      记录一次照料行动
 * POST /api/tree/upload             上传记录图片
 * POST /api/tree/{treeKey}/request  用户发起照料委托（浇水/施肥/除草/修剪/拍照，采摘除外）
 * GET  /api/tree/{treeKey}/requests 该树的委托列表（用户端）
 * GET  /api/tree/care/pending       农户端待处理委托
 * GET  /api/tree/care/done          农户端最近已完成委托
 * POST /api/tree/care/{id}/video    农户上传视频完成委托
 * GET  /api/tree/care/trees         农户端：全部果树（缺肥上报时选择）
 * POST /api/tree/{treeKey}/fertilizer     农户上报某棵树缺什么肥
 * GET  /api/tree/{treeKey}/fertilizer     用户端：该树的缺肥提醒
 * GET  /api/tree/fertilizer/list          农户端：全部缺肥求助
 * POST /api/tree/fertilizer/{id}/purchase 用户购买肥料
 */
@RestController
@RequestMapping("/api/tree")
public class TreeApiController {

    private final AdoptedTreeService treeService;
    private final TreeCareRequestService careRequestService;
    private final FertilizerRequestService fertilizerRequestService;
    private final FileStorageService fileStorageService;

    public TreeApiController(AdoptedTreeService treeService,
                             TreeCareRequestService careRequestService,
                             FertilizerRequestService fertilizerRequestService,
                             FileStorageService fileStorageService) {
        this.treeService = treeService;
        this.careRequestService = careRequestService;
        this.fertilizerRequestService = fertilizerRequestService;
        this.fileStorageService = fileStorageService;
    }

    @PostMapping("/adopt")
    public ResponseEntity<ApiResult<Map<String, Object>>> adopt(@RequestBody TreeAdoptForm form) {
        try {
            return ResponseEntity.ok(ApiResult.ok(treeService.adopt(form)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    @GetMapping("/list")
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> list(
            @RequestParam(required = false) Long userId) {
        try {
            return ResponseEntity.ok(ApiResult.ok(treeService.list(userId)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    @GetMapping("/{treeKey}")
    public ResponseEntity<ApiResult<Map<String, Object>>> detail(
            @PathVariable String treeKey,
            @RequestParam(required = false) Long userId) {
        try {
            return ResponseEntity.ok(ApiResult.ok(treeService.detail(treeKey, userId)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    @PostMapping("/{treeKey}/log")
    public ResponseEntity<ApiResult<Map<String, Object>>> addLog(
            @PathVariable String treeKey,
            @RequestBody TreeLogForm form) {
        try {
            return ResponseEntity.ok(ApiResult.ok(treeService.addLog(treeKey, form)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 上传照料记录图片，返回文件名与完整访问地址 */
    @PostMapping("/upload")
    public ResponseEntity<ApiResult<Map<String, Object>>> upload(
            @RequestParam(value = "file", required = false) MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return badRequest("请选择要上传的图片");
        }
        if (file.getSize() > 5 * 1024 * 1024L) {
            return badRequest("图片过大，请压缩后再试");
        }
        try {
            String fileName = fileStorageService.store(file);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("fileName", fileName);
            data.put("url", ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/image/")
                    .path(fileName)
                    .toUriString());
            return ResponseEntity.ok(ApiResult.ok(data));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 用户发起照料委托：浇水 / 施肥 / 除草 / 修剪 / 拍照（采摘不委托） */
    @PostMapping("/{treeKey}/request")
    public ResponseEntity<ApiResult<Map<String, Object>>> createRequest(
            @PathVariable String treeKey,
            @RequestBody Map<String, Object> body) {
        try {
            Long userId = body.get("userId") == null ? null : Long.valueOf(String.valueOf(body.get("userId")));
            String action = body.get("action") == null ? "" : String.valueOf(body.get("action"));
            String note = body.get("note") == null ? "" : String.valueOf(body.get("note"));
            return ResponseEntity.ok(ApiResult.ok(careRequestService.create(treeKey, userId, action, note)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 用户端：该树的委托列表 */
    @GetMapping("/{treeKey}/requests")
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> requests(
            @PathVariable String treeKey,
            @RequestParam(required = false) Long userId) {
        try {
            return ResponseEntity.ok(ApiResult.ok(careRequestService.listByTree(treeKey, userId)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 农户端：待处理委托 */
    @GetMapping("/care/pending")
    public ResponseEntity<ApiResult<Map<String, Object>>> pendingRequests() {
        return ResponseEntity.ok(ApiResult.ok(careRequestService.pendingList()));
    }

    /** 农户端：最近已完成委托（含视频） */
    @GetMapping("/care/done")
    public ResponseEntity<ApiResult<Map<String, Object>>> doneRequests() {
        return ResponseEntity.ok(ApiResult.ok(careRequestService.doneList()));
    }

    /** 农户上传现场视频完成委托 */
    @PostMapping("/care/{id}/video")
    public ResponseEntity<ApiResult<Map<String, Object>>> completeWithVideo(
            @PathVariable Long id,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "note", required = false) String note) {
        try {
            String fileName = fileStorageService.storeVideo(file);
            return ResponseEntity.ok(ApiResult.ok(careRequestService.complete(id, fileName, note)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 农户端：全部果树，缺肥上报时选择要巡的树 */
    @GetMapping("/care/trees")
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> farmerTrees() {
        return ResponseEntity.ok(ApiResult.ok(treeService.listAllForFarmer()));
    }

    /** 农户上报缺肥：缺什么肥、建议买什么肥料 */
    @PostMapping("/{treeKey}/fertilizer")
    public ResponseEntity<ApiResult<Map<String, Object>>> createFertilizerRequest(
            @PathVariable String treeKey,
            @RequestBody Map<String, Object> body) {
        try {
            return ResponseEntity.ok(ApiResult.ok(fertilizerRequestService.create(
                    treeKey,
                    text(body.get("farmerName")),
                    text(body.get("deficitType")),
                    text(body.get("fertilizerName")),
                    text(body.get("note")))));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 用户端：这棵树的缺肥提醒 */
    @GetMapping("/{treeKey}/fertilizer")
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> treeFertilizerRequests(
            @PathVariable String treeKey,
            @RequestParam(required = false) Long userId) {
        try {
            return ResponseEntity.ok(ApiResult.ok(fertilizerRequestService.listByTree(treeKey, userId)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 农户端：全部缺肥求助（含用户是否已购买） */
    @GetMapping("/fertilizer/list")
    public ResponseEntity<ApiResult<Map<String, Object>>> fertilizerList() {
        return ResponseEntity.ok(ApiResult.ok(fertilizerRequestService.listAll()));
    }

    /** 用户购买肥料（模拟下单） */
    @PostMapping("/fertilizer/{id}/purchase")
    public ResponseEntity<ApiResult<Map<String, Object>>> purchaseFertilizer(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        try {
            Long userId = body.get("userId") == null ? null : Long.valueOf(String.valueOf(body.get("userId")));
            return ResponseEntity.ok(ApiResult.ok(fertilizerRequestService.purchase(id, userId)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private <T> ResponseEntity<ApiResult<T>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResult.fail(400, message));
    }
}
