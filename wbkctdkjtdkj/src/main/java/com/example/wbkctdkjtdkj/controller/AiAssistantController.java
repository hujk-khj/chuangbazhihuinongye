package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.service.AiRipenessService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 小程序 AI 智能助手接口（无需登录）
 * 上传一张果子照片，返回成熟度识别结果
 */
@RestController
@RequestMapping("/api/ai")
public class AiAssistantController {

    /** 单张图片上限 5MB，与全局上传配置保持一致 */
    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    private final AiRipenessService aiRipenessService;

    public AiAssistantController(AiRipenessService aiRipenessService) {
        this.aiRipenessService = aiRipenessService;
    }

    @PostMapping("/ripeness")
    public ResponseEntity<ApiResult<Map<String, Object>>> ripeness(
            @RequestParam(value = "file", required = false) MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResult.fail(400, "请先选择一张果子照片"));
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body(ApiResult.fail(400, "仅支持上传图片文件"));
        }
        if (file.getSize() > MAX_SIZE) {
            return ResponseEntity.badRequest().body(ApiResult.fail(400, "图片过大，请压缩后再试"));
        }

        try {
            return ResponseEntity.ok(ApiResult.ok(
                    aiRipenessService.recognize(file.getBytes(), contentType)));
        } catch (Exception e) {
            String message = e.getMessage() == null ? "识别失败，请稍后重试" : e.getMessage();
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(ApiResult.fail(502, message));
        }
    }
}
