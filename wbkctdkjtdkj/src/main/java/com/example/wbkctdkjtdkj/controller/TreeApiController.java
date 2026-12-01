package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.TreeAdoptForm;
import com.example.wbkctdkjtdkj.dto.TreeLogForm;
import com.example.wbkctdkjtdkj.service.AdoptedTreeService;
import com.example.wbkctdkjtdkj.service.FileStorageService;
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
 * POST /api/tree/adopt          领养果树
 * GET  /api/tree/list           我的果园
 * GET  /api/tree/{treeKey}      果树详情 + 成长记录
 * POST /api/tree/{treeKey}/log  记录一次照料行动
 * POST /api/tree/upload         上传记录图片
 */
@RestController
@RequestMapping("/api/tree")
public class TreeApiController {

    private final AdoptedTreeService treeService;
    private final FileStorageService fileStorageService;

    public TreeApiController(AdoptedTreeService treeService,
                             FileStorageService fileStorageService) {
        this.treeService = treeService;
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

    private <T> ResponseEntity<ApiResult<T>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResult.fail(400, message));
    }
}
