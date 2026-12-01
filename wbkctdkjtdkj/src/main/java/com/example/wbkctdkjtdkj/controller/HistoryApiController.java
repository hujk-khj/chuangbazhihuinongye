package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.HistoryForm;
import com.example.wbkctdkjtdkj.entity.BrowseRecord;
import com.example.wbkctdkjtdkj.service.HistoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序浏览记录接口（无需登录，按 userId 区分账号）
 * GET  /api/history/browse?userId=   浏览记录
 * POST /api/history/browse           记录浏览
 */
@RestController
@RequestMapping("/api/history")
public class HistoryApiController {

    private final HistoryService historyService;

    public HistoryApiController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping("/browse")
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> browse(@RequestParam Long userId) {
        List<Map<String, Object>> data = historyService.browseOf(userId).stream()
                .map(this::browseView)
                .toList();
        return ResponseEntity.ok(ApiResult.ok(data));
    }

    @PostMapping("/browse")
    public ResponseEntity<ApiResult<Object>> addBrowse(@Valid @RequestBody HistoryForm form,
                                                       BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return badRequest(bindingResult.getAllErrors().get(0).getDefaultMessage());
        }
        if (form.getProductId() == null) {
            return badRequest("缺少商品标识");
        }
        try {
            historyService.recordBrowse(form.getUserId(), form.getProductId());
            return ResponseEntity.ok(ApiResult.ok(null));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 浏览记录字段，封面图转为完整访问地址 */
    private Map<String, Object> browseView(BrowseRecord record) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", record.getId());
        view.put("productId", record.getProductId());
        view.put("productName", record.getProductName());
        view.put("coverImage", imageUrl(record.getCoverImage()));
        view.put("priceText", record.getPriceText());
        view.put("unit", record.getUnit());
        view.put("viewedAt", record.getViewedAtText());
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

    private ResponseEntity<ApiResult<Object>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResult.fail(400, message));
    }
}
