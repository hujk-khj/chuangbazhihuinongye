package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.FarmerTraceForm;
import com.example.wbkctdkjtdkj.dto.TraceForm;
import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.entity.TraceRecord;
import com.example.wbkctdkjtdkj.entity.TreeSample;
import com.example.wbkctdkjtdkj.service.AppUserService;
import com.example.wbkctdkjtdkj.service.FileStorageService;
import com.example.wbkctdkjtdkj.service.TraceService;
import com.example.wbkctdkjtdkj.service.TreeSampleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序农户端接口（无需后台登录，仅农户账号可用）
 * 覆盖：缺肥样本采集、溯源码录入与二维码生成、图片上传
 */
@RestController
@RequestMapping("/api/farmer")
public class FarmerApiController {

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** 允许上传图片的环节 */
    private static final List<String> STAGES = TraceService.STAGES;

    private final AppUserService appUserService;
    private final TreeSampleService treeSampleService;
    private final TraceService traceService;
    private final FileStorageService fileStorageService;

    public FarmerApiController(AppUserService appUserService,
                               TreeSampleService treeSampleService,
                               TraceService traceService,
                               FileStorageService fileStorageService) {
        this.appUserService = appUserService;
        this.treeSampleService = treeSampleService;
        this.traceService = traceService;
        this.fileStorageService = fileStorageService;
    }

    // ==================== 图片上传 ====================

    /** 手机拍照后先上传图片，返回文件名，供溯源环节引用 */
    @PostMapping("/upload")
    public ResponseEntity<ApiResult<Map<String, Object>>> upload(@RequestParam("file") MultipartFile file,
                                                                 @RequestParam String username) {
        if (requireFarmer(username) == null) {
            return badRequest("仅农户账号可上传图片");
        }
        String fileName = fileStorageService.store(file);
        if (fileName == null) {
            return badRequest("请选择一张图片");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fileName", fileName);
        data.put("url", imageUrl(fileName));
        return ResponseEntity.ok(ApiResult.ok(data));
    }

    // ==================== 缺肥样本采集 ====================

    /** 当前农户上传过的样本，最新的在前 */
    @GetMapping("/samples")
    public ResponseEntity<ApiResult<Map<String, Object>>> samples(@RequestParam String username) {
        AppUser farmer = requireFarmer(username);
        if (farmer == null) {
            return badRequest("仅农户账号可使用拍照采集");
        }

        List<TreeSample> samples = treeSampleService.findByUploader(farmer.getUsername());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", samples.size());
        data.put("samples", samples.stream().map(this::sampleView).toList());
        return ResponseEntity.ok(ApiResult.ok(data));
    }

    /** 上传一张树苗照片作为缺肥训练样本 */
    @PostMapping("/samples")
    public ResponseEntity<ApiResult<Map<String, Object>>> uploadSample(@RequestParam("file") MultipartFile file,
                                                                       @RequestParam String username,
                                                                       @RequestParam(defaultValue = "待标注") String label,
                                                                       @RequestParam(required = false) String note) {
        AppUser farmer = requireFarmer(username);
        if (farmer == null) {
            return badRequest("仅农户账号可使用拍照采集");
        }
        try {
            TreeSample sample = treeSampleService.save(file, label, note, farmer.getUsername());
            return ResponseEntity.ok(ApiResult.ok(sampleView(sample)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    // ==================== 溯源记录 ====================

    /** 全部溯源记录，最新的在前 */
    @GetMapping("/traces")
    public ResponseEntity<ApiResult<Map<String, Object>>> traces(@RequestParam String username) {
        if (requireFarmer(username) == null) {
            return badRequest("仅农户账号可管理溯源码");
        }
        List<TraceRecord> records = traceService.findAll();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", records.size());
        data.put("traces", records.stream().map(this::traceSummary).toList());
        return ResponseEntity.ok(ApiResult.ok(data));
    }

    /** 单条溯源记录详情（含各环节文字与图片） */
    @GetMapping("/traces/{traceKey}")
    public ResponseEntity<ApiResult<Map<String, Object>>> traceDetail(@PathVariable String traceKey,
                                                                      @RequestParam String username) {
        if (requireFarmer(username) == null) {
            return badRequest("仅农户账号可管理溯源码");
        }
        return traceService.findByKey(traceKey)
                .map(record -> ResponseEntity.ok(ApiResult.ok(traceDetailView(record))))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResult.fail(404, "溯源记录不存在")));
    }

    /** 新建溯源记录 */
    @PostMapping("/traces")
    public ResponseEntity<ApiResult<Map<String, Object>>> createTrace(@RequestBody FarmerTraceForm form,
                                                                      @RequestParam String username) {
        AppUser farmer = requireFarmer(username);
        if (farmer == null) {
            return badRequest("仅农户账号可管理溯源码");
        }
        String error = validateTrace(form);
        if (error != null) {
            return badRequest(error);
        }
        TraceRecord record = traceService.create(toTraceForm(form), farmer.getUsername(), images(form));
        return ResponseEntity.ok(ApiResult.ok(traceDetailView(record)));
    }

    /** 保存溯源记录：覆盖文字并追加新图片 */
    @PutMapping("/traces/{traceKey}")
    public ResponseEntity<ApiResult<Map<String, Object>>> updateTrace(@PathVariable String traceKey,
                                                                      @RequestBody FarmerTraceForm form,
                                                                      @RequestParam String username) {
        if (requireFarmer(username) == null) {
            return badRequest("仅农户账号可管理溯源码");
        }
        String error = validateTrace(form);
        if (error != null) {
            return badRequest(error);
        }
        try {
            TraceRecord record = traceService.updateAll(traceKey, toTraceForm(form), images(form));
            return ResponseEntity.ok(ApiResult.ok(traceDetailView(record)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 生成对外溯源码（需种植、施肥、采摘信息完整） */
    @PostMapping("/traces/{traceKey}/code")
    public ResponseEntity<ApiResult<Map<String, Object>>> generateCode(@PathVariable String traceKey,
                                                                       @RequestParam String username) {
        AppUser farmer = requireFarmer(username);
        if (farmer == null) {
            return badRequest("仅农户账号可管理溯源码");
        }
        try {
            TraceRecord record = traceService.generateCode(traceKey, farmer.getUsername());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("traceKey", record.getTraceKey());
            data.put("code", record.getCodeValue());
            data.put("qrcodeUrl", "/api/traces/" + record.getCodeValue() + "/qrcode");
            return ResponseEntity.ok(ApiResult.ok(data));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    // ==================== 组装与校验 ====================

    private AppUser requireFarmer(String username) {
        return appUserService.findByUsername(username)
                .filter(AppUser::isFarmer)
                .filter(AppUser::isApproved)
                .orElse(null);
    }

    private String validateTrace(FarmerTraceForm form) {
        if (form == null || !StringUtils.hasText(form.getProductName())) {
            return "请输入产品名称";
        }
        if (form.getProductName().trim().length() > 100) {
            return "产品名称不能超过 100 个字符";
        }
        for (String text : List.of(text(form.getPlanting()), text(form.getFertilizing()),
                text(form.getCare()), text(form.getHarvesting()), text(form.getPackaging()),
                text(form.getQualityReport()), text(form.getSales()))) {
            if (text.length() > 500) {
                return "单个环节说明不能超过 500 个字符";
            }
        }
        return null;
    }

    private TraceForm toTraceForm(FarmerTraceForm form) {
        TraceForm target = new TraceForm();
        target.setProductName(form.getProductName().trim());
        target.setPlanting(trim(form.getPlanting()));
        target.setFertilizing(trim(form.getFertilizing()));
        target.setCare(trim(form.getCare()));
        target.setHarvesting(trim(form.getHarvesting()));
        target.setPackaging(trim(form.getPackaging()));
        target.setQualityReport(trim(form.getQualityReport()));
        target.setSales(trim(form.getSales()));
        return target;
    }

    /** 过滤非法环节与非法文件名，避免写入异常数据 */
    private Map<String, List<String>> images(FarmerTraceForm form) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        if (form.getImages() == null) {
            return result;
        }
        for (String stage : STAGES) {
            List<String> names = form.getImages().get(stage);
            if (names == null || names.isEmpty()) {
                continue;
            }
            result.put(stage, names.stream()
                    .filter(StringUtils::hasText)
                    .filter(name -> name.matches("[A-Za-z0-9._-]{1,150}"))
                    .toList());
        }
        return result;
    }

    private Map<String, Object> sampleView(TreeSample sample) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", sample.getId());
        view.put("url", imageUrl(sample.getFileName()));
        view.put("label", sample.getLabel());
        view.put("note", sample.getNote());
        view.put("time", sample.getCreatedAt() == null
                ? "" : sample.getCreatedAt().format(TIME_FORMATTER));
        return view;
    }

    private Map<String, Object> traceSummary(TraceRecord record) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("traceKey", record.getTraceKey());
        view.put("productName", record.getProductName());
        view.put("code", record.getCodeValue());
        view.put("codeGenerated", record.isCodeGenerated());
        view.put("auditStatus", record.getAuditStatus().name());
        view.put("auditStatusText", record.getAuditStatusText());
        view.put("time", record.getCreatedAtText());
        Map<String, List<String>> images = traceService.imagesOf(record);
        List<String> planting = images.get("planting");
        view.put("cover", planting == null || planting.isEmpty() ? null : imageUrl(planting.get(0)));
        view.put("imageCount", images.values().stream().mapToInt(List::size).sum());
        return view;
    }

    private Map<String, Object> traceDetailView(TraceRecord record) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("traceKey", record.getTraceKey());
        view.put("productName", record.getProductName());
        view.put("code", record.getCodeValue());
        view.put("codeGenerated", record.isCodeGenerated());
        view.put("qrcodeUrl", record.isCodeGenerated()
                ? "/api/traces/" + record.getCodeValue() + "/qrcode" : null);
        view.put("auditStatusText", record.getAuditStatusText());
        view.put("planting", record.getPlanting());
        view.put("fertilizing", record.getFertilizing());
        view.put("care", record.getCare());
        view.put("harvesting", record.getHarvesting());
        view.put("packaging", record.getPackaging());
        view.put("qualityReport", record.getQualityReport());
        view.put("sales", record.getSales());

        Map<String, List<String>> images = traceService.imagesOf(record);
        Map<String, List<String>> imageUrls = new LinkedHashMap<>();
        images.forEach((stage, names) -> imageUrls.put(stage,
                names.stream().map(this::imageUrl).toList()));
        view.put("images", imageUrls);
        return view;
    }

    private String imageUrl(String fileName) {
        if (!StringUtils.hasText(fileName)) {
            return null;
        }
        if (fileName.startsWith("http://") || fileName.startsWith("https://")) {
            return fileName;
        }
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/image/")
                .path(fileName)
                .toUriString();
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String text(String value) {
        return value == null ? "" : value.trim();
    }

    private <T> ResponseEntity<ApiResult<T>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResult.fail(400, message));
    }
}
