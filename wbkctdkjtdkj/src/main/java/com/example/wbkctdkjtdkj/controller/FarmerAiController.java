package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.AiChatForm;
import com.example.wbkctdkjtdkj.dto.AiChatMessage;
import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.service.AiAssistantService;
import com.example.wbkctdkjtdkj.service.AppUserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序农户端 AI 助手接口（仅农户账号可用）
 * 提供农业科普对话与拍照识别缺素症。
 */
@RestController
@RequestMapping("/api/farmer/ai")
public class FarmerAiController {

    /** 单张诊断图片上限 10MB */
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;

    private final AppUserService appUserService;
    private final AiAssistantService aiAssistantService;

    public FarmerAiController(AppUserService appUserService,
                              AiAssistantService aiAssistantService) {
        this.appUserService = appUserService;
        this.aiAssistantService = aiAssistantService;
    }

    /** 农业科普问答 */
    @PostMapping("/chat")
    public ResponseEntity<ApiResult<Map<String, Object>>> chat(@RequestBody AiChatForm form) {
        if (requireFarmer(form == null ? null : form.getUsername()) == null) {
            return badRequest("仅农户账号可使用 AI 助手");
        }
        String question = form.getQuestion() == null ? "" : form.getQuestion().trim();
        if (question.isEmpty()) {
            return badRequest("请输入想问的问题");
        }
        if (question.length() > 1000) {
            return badRequest("问题太长了，请精简到 1000 字以内");
        }

        List<AiChatMessage> history = form.getHistory();
        if (history != null && history.size() > 8) {
            history = history.subList(history.size() - 8, history.size());
        }

        try {
            String reply = aiAssistantService.chat(question, history);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("reply", reply);
            return ResponseEntity.ok(ApiResult.ok(data));
        } catch (IllegalStateException e) {
            return badRequest(e.getMessage());
        }
    }

    /** 拍照识别缺什么肥 */
    @PostMapping("/diagnose")
    public ResponseEntity<ApiResult<Map<String, Object>>> diagnose(@RequestParam("file") MultipartFile file,
                                                                   @RequestParam String username,
                                                                   @RequestParam(required = false) String note) {
        if (requireFarmer(username) == null) {
            return badRequest("仅农户账号可使用 AI 助手");
        }
        if (file == null || file.isEmpty()) {
            return badRequest("请先拍摄或选择一张叶片照片");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return badRequest("只支持图片文件");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            return badRequest("图片太大了，请压缩后重试");
        }
        try {
            return ResponseEntity.ok(ApiResult.ok(
                    aiAssistantService.diagnose(file.getBytes(), contentType, note)));
        } catch (IllegalStateException e) {
            return badRequest(e.getMessage());
        } catch (Exception e) {
            return badRequest("读取图片失败，请重新拍摄");
        }
    }

    private AppUser requireFarmer(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return appUserService.findByUsername(username)
                .filter(AppUser::isFarmer)
                .filter(AppUser::isApproved)
                .orElse(null);
    }

    private <T> ResponseEntity<ApiResult<T>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResult.fail(400, message));
    }
}
