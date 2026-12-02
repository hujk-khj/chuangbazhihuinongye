package com.example.wbkctdkjtdkj.controller;

import com.example.wbkctdkjtdkj.dto.ApiResult;
import com.example.wbkctdkjtdkj.dto.AppUserForm;
import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.service.AppUserService;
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
import java.util.Optional;

/**
 * 小程序账号接口（无需登录）
 * POST /api/user/register 注册
 * POST /api/user/login    登录
 */
@RestController
@RequestMapping("/api/user")
public class AppUserApiController {

    private final AppUserService appUserService;

    public AppUserApiController(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    /** 注册成功后直接返回账号信息，前端可视为已登录 */
    @PostMapping("/register")
    public ResponseEntity<ApiResult<Map<String, Object>>> register(@Valid @RequestBody AppUserForm form,
                                                                   BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return badRequest(bindingResult.getAllErrors().get(0).getDefaultMessage());
        }
        try {
            AppUser user = appUserService.register(form.getUsername(), form.getPassword(), form.getRole());
            return ResponseEntity.ok(ApiResult.ok(view(user)));
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResult<Map<String, Object>>> login(@Valid @RequestBody AppUserForm form,
                                                                BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return badRequest(bindingResult.getAllErrors().get(0).getDefaultMessage());
        }
        Optional<AppUser> user = appUserService.login(form.getUsername(), form.getPassword());
        if (user.isEmpty()) {
            return badRequest("用户名或密码错误");
        }
        AppUser account = user.get();
        // 农户账号必须经最高管理员审核通过后才能进入农户端
        if (account.isFarmer() && !account.isApproved()) {
            return badRequest(account.isRejected()
                    ? "该农户申请未通过审核，请联系管理员"
                    : "农户账号正在审核中，请等待最高管理员通过后再登录");
        }
        return ResponseEntity.ok(ApiResult.ok(view(account)));
    }

    /** 只返回必要字段，绝不返回密码 */
    private Map<String, Object> view(AppUser user) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", user.getId());
        view.put("username", user.getUsername());
        view.put("role", user.isFarmer() ? "FARMER" : "USER");
        view.put("statusText", user.getStatusText());
        view.put("pending", user.isPending());
        view.put("approved", user.isApproved());
        return view;
    }

    private ResponseEntity<ApiResult<Map<String, Object>>> badRequest(String message) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResult.fail(400, message));
    }
}
