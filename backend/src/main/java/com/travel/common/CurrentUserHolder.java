package com.travel.common;

import com.travel.entity.SysUser;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

public class CurrentUserHolder {
    public static SysUser get() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) return null;
        HttpServletRequest req = attrs.getRequest();
        Object u = req.getAttribute("currentUser");
        return u == null ? null : (SysUser) u;
    }

    public static SysUser require() {
        SysUser u = get();
        if (u == null) throw new BusinessException(ErrorCode.AUTH_001, 401, "未登录");
        return u;
    }
}
