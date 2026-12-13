package com.example.wbkctdkjtdkj.config;

import com.example.wbkctdkjtdkj.entity.Role;
import com.example.wbkctdkjtdkj.interceptor.LoginInterceptor;
import com.example.wbkctdkjtdkj.interceptor.RoleInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;
import java.util.Set;

/**
 * Web 配置：密码加密器 + 登录/权限拦截器 + 上传图片静态映射
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** 图片存储目录，与 FileStorageService 保持一致 */
    @Value("${app.upload-dir:image}")
    private String uploadDir;

    /** 使用 BCrypt 存储密码 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** 把 /image/** 与 /video/** 映射到本地 image 目录，扫码用户无需登录即可查看 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/image/**").addResourceLocations(location);
        registry.addResourceHandler("/video/**").addResourceLocations(location);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 未登录访问后台页面时跳转登录页；对外接口与图片目录公开访问
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns("/login", "/api/**", "/image/**", "/video/**", "/images/**",
                        "/css/**", "/js/**", "/favicon.ico", "/error", "/error/**");

        // 用户管理（后台账号 + 小程序账号审核与删除）：仅最高管理员
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN)))
                .addPathPatterns("/users", "/users/**");

        // 预约采摘：经营商负责入园安排，最高管理员也可
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.OPERATOR)))
                .addPathPatterns("/pick-bookings", "/pick-bookings/**");

        // 商品管理：销售端负责上架与维护，最高管理员也可
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.OPERATOR)))
                .addPathPatterns("/products", "/products/**");
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.OPERATOR), "POST"))
                .addPathPatterns("/products", "/products/*/delete");

        // 删除溯源档案：仅最高管理员
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN), "POST"))
                .addPathPatterns("/traces/*/delete");

        // 新增溯源：农户录入，最高管理员也可
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.FARMER)))
                .addPathPatterns("/traces/new");
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.FARMER), "POST"))
                .addPathPatterns("/traces");

        // 各环节按分工开放：田间管护（农户）/ 经营环节（经营商）/ 审核（最高管理员）
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.FARMER)))
                .addPathPatterns("/traces/*/field", "/traces/*/field/**");
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.OPERATOR)))
                .addPathPatterns("/traces/*/operations", "/traces/*/operations/**");

        // 生成溯源码：销售端负责
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.OPERATOR), "POST"))
                .addPathPatterns("/traces/*/generate-code");
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN)))
                .addPathPatterns("/traces/*/audit", "/traces/*/audit/**");

        // 数据分析：销售端查看购买倾向，最高管理员也可
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN, Role.OPERATOR)))
                .addPathPatterns("/analytics", "/analytics/**");

        // 最高管理员专属：商品评价、照料委托、缺肥样本、果园监控、土壤监测
        registry.addInterceptor(new RoleInterceptor(Set.of(Role.SUPER_ADMIN)))
                .addPathPatterns("/reviews", "/reviews/**",
                        "/care-requests", "/care-requests/**",
                        "/samples", "/samples/**",
                        "/monitor", "/monitor/**",
                        "/soil", "/soil/**");
    }
}
