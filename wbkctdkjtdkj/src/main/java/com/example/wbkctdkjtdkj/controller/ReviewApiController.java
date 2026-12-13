package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.ReviewForm;
import com.example.wbkctdkjtdkj.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 小程序商品评价接口
 * GET  /api/reviews?productId=&userId=  评价列表与评价资格
 * POST /api/reviews                     提交或修改评价（需先购买）
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewApiController {

    private final ReviewService reviewService;

    public ReviewApiController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ResponseEntity<ApiResult<Map<String, Object>>> list(@RequestParam Long productId,
                                                               @RequestParam(required = false) Long userId) {
        try {
            return ResponseEntity.ok(ApiResult.ok(reviewService.summary(productId, userId)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResult.fail(400, e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<ApiResult<Map<String, Object>>> save(@Valid @RequestBody ReviewForm form,
                                                               BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResult.fail(400, bindingResult.getAllErrors().get(0).getDefaultMessage()));
        }
        try {
            return ResponseEntity.ok(ApiResult.ok(reviewService.save(
                    form.getUserId(), form.getProductId(), form.getRating(), form.getContent())));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResult.fail(400, e.getMessage()));
        }
    }
}
