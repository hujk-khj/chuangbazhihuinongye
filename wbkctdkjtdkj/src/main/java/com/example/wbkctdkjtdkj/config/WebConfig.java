package com.example.wbkctdkjtdkj.config;

import com.example.wbkctdkjtdkj.interceptor.AdminInterceptor;
import com.example.wbkctdkjtdkj.interceptor.LoginInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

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

    /** 把 /image/** 映射到本地 image 目录，扫码用户无需登录即可查看 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/image/**").addResourceLocations(location);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 未登录访问后台页面时跳转登录页；对外接口与图片目录公开访问
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns("/login", "/api/**", "/image/**", "/images/**",
                        "/css/**", "/js/**", "/favicon.ico", "/error", "/error/**");

        // 用户管理仅管理员可访问
        registry.addInterceptor(new AdminInterceptor())
                .addPathPatterns("/users", "/users/**");
    }
}
