package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.FavoriteForm;
import com.example.wbkctdkjtdkj.entity.Favorite;
import com.example.wbkctdkjtdkj.service.FavoriteService;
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
 * 小程序收藏接口
 * GET  /api/favorites?userId=                 收藏列表
 * GET  /api/favorites/check?userId=&productId= 查询是否已收藏
 * POST /api/favorites/toggle                  收藏 / 取消收藏
 */
@RestController
@RequestMapping("/api/favorites")
public class FavoriteApiController {

    private final FavoriteService favoriteService;

    public FavoriteApiController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public ResponseEntity<ApiResult<List<Map<String, Object>>>> list(@RequestParam Long userId) {
        List<Map<String, Object>> data = favoriteService.listOf(userId).stream()
                .map(this::view)
                .toList();
        return ResponseEntity.ok(ApiResult.ok(data));
    }

    @GetMapping("/check")
    public ResponseEntity<ApiResult<Map<String, Object>>> check(@RequestParam Long userId,
                                                                @RequestParam Long productId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("favorited", favoriteService.isFavorite(userId, productId));
        return ResponseEntity.ok(ApiResult.ok(data));
    }

    @PostMapping("/toggle")
    public ResponseEntity<ApiResult<Map<String, Object>>> toggle(@Valid @RequestBody FavoriteForm form,
                                                                 BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResult.fail(400, bindingResult.getAllErrors().get(0).getDefaultMessage()));
        }
        try {
            boolean favorited = favoriteService.toggle(form.getUserId(), form.getProductId());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("favorited", favorited);
            return ResponseEntity.ok(ApiResult.ok(data));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResult.fail(400, e.getMessage()));
        }
    }

    /** 收藏记录字段，封面图转为完整访问地址 */
    private Map<String, Object> view(Favorite favorite) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", favorite.getId());
        view.put("productId", favorite.getProductId());
        view.put("productName", favorite.getProductName());
        view.put("coverImage", imageUrl(favorite.getCoverImage()));
        view.put("priceText", favorite.getPriceText());
        view.put("unit", favorite.getUnit());
        view.put("createdAt", favorite.getCreatedAtText());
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
}
