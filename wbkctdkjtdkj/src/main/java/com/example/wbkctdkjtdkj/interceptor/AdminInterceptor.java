package com.example.wbkctdkjtdkj.interceptor;

import com.example.wbkctdkjtdkj.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理员拦截：普通用户访问用户管理时退回概览页
 */
public class AdminInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        User loginUser = session == null ? null : (User) session.getAttribute("loginUser");

        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (!loginUser.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/dashboard?denied=1");
            return false;
        }
        return true;
    }
}
