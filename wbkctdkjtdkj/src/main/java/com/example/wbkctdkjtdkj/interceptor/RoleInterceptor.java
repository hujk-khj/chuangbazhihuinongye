package com.example.wbkctdkjtdkj.interceptor;

import com.example.wbkctdkjtdkj.entity.Role;
import com.example.wbkctdkjtdkj.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * 角色拦截：按农业产业链分工限制页面与操作
 * 可指定允许的角色以及生效的请求方法（为空表示所有方法）
 */
public class RoleInterceptor implements HandlerInterceptor {

    private final Set<Role> allowedRoles;
    private final Set<String> methods;

    public RoleInterceptor(Set<Role> allowedRoles, String... methods) {
        this.allowedRoles = allowedRoles;
        this.methods = Set.of(methods);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 只拦截指定的请求方法，例如仅限制 POST 提交
        if (!methods.isEmpty() && !methods.contains(request.getMethod())) {
            return true;
        }

        HttpSession session = request.getSession(false);
        User loginUser = session == null ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (loginUser.getRole() == null || !allowedRoles.contains(loginUser.getRole())) {
            response.sendRedirect(request.getContextPath() + "/dashboard?denied=1");
            return false;
        }
        return true;
    }
}
