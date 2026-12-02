package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.PickBookingForm;
import com.example.wbkctdkjtdkj.entity.PickBooking;
import com.example.wbkctdkjtdkj.service.PickBookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 小程序预约采摘接口
 * GET  /api/pick/options        未来 14 天余量
 * POST /api/pick/book           提交预约
 * GET  /api/pick/mine           我的预约
 * POST /api/pick/{id}/cancel    取消预约
 */
@RestController
@RequestMapping("/api/pick")
public class PickBookingApiController {

    private final PickBookingService pickBookingService;

    public PickBookingApiController(PickBookingService pickBookingService) {
        this.pickBookingService = pickBookingService;
    }

    @GetMapping("/options")
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> options() {
        return ResponseEntity.ok(ApiResult.ok(pickBookingService.options()));
    }

    @PostMapping("/book")
    public ResponseEntity<ApiResult<Map<String, Object>>> book(@RequestBody PickBookingForm form) {
        try {
            PickBooking booking = pickBookingService.book(form);
            return ResponseEntity.ok(ApiResult.ok(pickBookingService.view(booking)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    @GetMapping("/mine")
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> mine(
            @RequestParam(required = false) Long userId) {
        try {
            List<Map<String, Object>> bookings = pickBookingService.listMine(userId)
                    .stream()
                    .map(pickBookingService::view)
                    .toList();
            return ResponseEntity.ok(ApiResult.ok(bookings));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResult<Void>> cancel(@PathVariable Long id,
                                                  @RequestParam(required = false) Long userId) {
        try {
            pickBookingService.cancel(id, userId);
            return ResponseEntity.ok(ApiResult.ok(null));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    private <T> ResponseEntity<ApiResult<T>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResult.fail(400, message));
    }
}
