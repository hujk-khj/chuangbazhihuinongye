package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.entity.Product;
import com.example.wbkctdkjtdkj.service.ProductService;
import com.example.wbkctdkjtdkj.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 对外商品接口（供微信小程序商城调用，无需登录）
 * GET /api/products       商品列表
 * GET /api/products/{id}  商品详情
 */
@RestController
@RequestMapping("/api/products")
public class ProductApiController {

    private final ProductService productService;
    private final ReviewService reviewService;

    public ProductApiController(ProductService productService, ReviewService reviewService) {
        this.productService = productService;
        this.reviewService = reviewService;
    }

    @GetMapping
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> list() {
        List<Map<String, Object>> data = productService.findAll().stream()
                .map(this::toView)
                .toList();
        return ResponseEntity.ok(ApiResult.ok(data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResult<Map<String, Object>>> detail(@PathVariable Long id) {
        return productService.findById(id)
                .map(product -> ResponseEntity.ok(ApiResult.ok(toView(product))))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResult.fail(404, "商品不存在")));
    }

    /** 实体转为接口字段 */
    private Map<String, Object> toView(Product product) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", product.getId());
        view.put("name", product.getName());
        view.put("price", product.getPrice());
        view.put("priceText", product.getPriceText());
        view.put("unit", product.getUnit());
        view.put("summary", product.getSummary());
        view.put("coverImage", imageUrl(product.getCoverImage()));
        view.put("traceKey", product.getTraceKey());
        view.putAll(reviewService.stats(product.getId()));
        return view;
    }

    /** 封面图完整访问地址；在线 URL 原样返回，未上传时返回 null */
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
}
