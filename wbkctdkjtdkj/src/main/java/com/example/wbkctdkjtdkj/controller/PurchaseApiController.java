package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.PurchaseForm;
import com.example.wbkctdkjtdkj.entity.PurchaseRecord;
import com.example.wbkctdkjtdkj.service.PurchaseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 小程序购买接口
 * POST /api/purchases 确认下单
 */
@RestController
@RequestMapping("/api/purchases")
public class PurchaseApiController {

    private final PurchaseService purchaseService;

    public PurchaseApiController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @PostMapping
    public ResponseEntity<ApiResult<Map<String, Object>>> create(@Valid @RequestBody PurchaseForm form,
                                                                 BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResult.fail(400, bindingResult.getAllErrors().get(0).getDefaultMessage()));
        }
        try {
            PurchaseRecord record = purchaseService.record(
                    form.getUserId(), form.getProductId(), form.getQuantity());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", record.getId());
            data.put("quantity", record.getQuantity());
            return ResponseEntity.ok(ApiResult.ok(data));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResult.fail(400, e.getMessage()));
        }
    }
}
