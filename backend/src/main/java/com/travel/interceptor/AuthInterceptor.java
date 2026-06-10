package com.travel.interceptor;

import com.travel.common.TokenStore;
import com.travel.entity.SysUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired
    private TokenStore tokenStore;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        if (uri.contains("/ws")) {
            return true;
        }
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (token == null || token.isEmpty()) {
            token = request.getHeader("token");
        }
        SysUser user = token == null ? null : tokenStore.get(token);
        String path = request.getRequestURI();
        boolean adminPath = path.contains("/admin/");
        if (user == null) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"errorCode\":\"AUTH_001\",\"message\":\"未登录或登录已过期\"}");
            return false;
        }
        if (adminPath && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            response.setStatus(403);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"errorCode\":\"AUTH_002\",\"message\":\"无权限\"}");
            return false;
        }
        request.setAttribute("currentUser", user);
        return true;
    }
}
