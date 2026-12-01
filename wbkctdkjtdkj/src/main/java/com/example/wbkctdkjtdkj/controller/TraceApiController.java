package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.entity.TraceRecord;
import com.example.wbkctdkjtdkj.service.TraceService;
import com.example.wbkctdkjtdkj.util.QrCodeUtil;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 对外溯源查询接口（供微信小程序调用，无需登录）
 * GET /api/traces/{key}
 */
@RestController
@RequestMapping("/api/traces")
public class TraceApiController {

    private final TraceService traceService;

    public TraceApiController(TraceService traceService) {
        this.traceService = traceService;
    }

    /** 根据对外溯源码查询溯源信息 */
    @GetMapping("/{key}")
    public ResponseEntity<ApiResult<Map<String, Object>>> detail(@PathVariable String key) {
        return traceService.findByCode(key.trim())
                .map(record -> ResponseEntity.ok(ApiResult.ok(toView(record))))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResult.fail(404, "溯源码不存在：" + key)));
    }

    /**
     * 溯源码二维码图片（公开访问，供小程序保存到相册）
     * GET /api/traces/{key}/qrcode
     */
    @GetMapping(value = "/{key}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qrcode(@PathVariable String key) {
        TraceRecord record = traceService.findByCode(key.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "溯源码不存在"));
        String code = record.getCodeValue();

        byte[] png;
        try {
            png = QrCodeUtil.generatePng(code, 360);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "二维码生成失败");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(png, headers, HttpStatus.OK);
    }

    /** 实体转为接口字段，避免直接暴露数据库结构 */
    private Map<String, Object> toView(TraceRecord record) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("traceKey", record.getCodeValue());
        view.put("productName", record.getProductName());
        view.put("planting", record.getPlanting());
        view.put("fertilizing", record.getFertilizing());
        view.put("care", record.getCare());
        view.put("harvesting", record.getHarvesting());
        view.put("packaging", record.getPackaging());
        view.put("qualityReport", record.getQualityReport());
        view.put("sales", record.getSales());
        // 各环节图片完整访问地址（可能多张），未上传时为空数组
        Map<String, List<String>> images = traceService.imagesOf(record);
        view.put("plantingImages", imageUrls(images.get("planting")));
        view.put("fertilizingImages", imageUrls(images.get("fertilizing")));
        view.put("careImages", imageUrls(images.get("care")));
        view.put("harvestingImages", imageUrls(images.get("harvesting")));
        view.put("packagingImages", imageUrls(images.get("packaging")));
        view.put("qualityImages", imageUrls(images.get("quality")));
        view.put("salesImages", imageUrls(images.get("sales")));
        return view;
    }

    /** 把图片文件名列表拼接成完整可访问地址，供小程序直接加载 */
    private List<String> imageUrls(List<String> fileNames) {
        if (fileNames == null || fileNames.isEmpty()) {
            return List.of();
        }
        String base = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/image/")
                .toUriString();
        return fileNames.stream()
                .filter(StringUtils::hasText)
                .map(fileName -> fileName.startsWith("http://") || fileName.startsWith("https://")
                        ? fileName
                        : base + fileName)
                .toList();
    }
}
