package com.hainan.freeport.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class AuthContext {

    private static HttpServletRequest request() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }

    public static Long userId() {
        HttpServletRequest req = request();
        if (req == null) return null;
        Object v = req.getAttribute("auth_user_id");
        if (v == null) return null;
        if (v instanceof Long) return (Long) v;
        if (v instanceof Integer) return ((Integer) v).longValue();
        return Long.parseLong(v.toString());
    }

    public static String username() {
        HttpServletRequest req = request();
        if (req == null) return null;
        Object v = req.getAttribute("auth_username");
        return v == null ? null : v.toString();
    }

    public static String role() {
        HttpServletRequest req = request();
        if (req == null) return null;
        Object v = req.getAttribute("auth_role");
        return v == null ? null : v.toString();
    }

    public static String permissions() {
        HttpServletRequest req = request();
        if (req == null) return null;
        Object v = req.getAttribute("auth_permissions");
        return v == null ? null : v.toString();
    }

    public static boolean hasPermission(String permission) {
        if (permission == null || permission.trim().isEmpty()) return false;
        // admin 终端管理员：无条件放行
        if (isAdmin()) return true;
        String perms = permissions();
        if (perms == null || perms.trim().isEmpty()) return false;
        String p = permission.trim();
        for (String item : perms.split(",")) {
            if (item != null && item.trim().equalsIgnoreCase(p)) return true;
        }
        return false;
    }

    public static boolean isAdmin() {
        String u = username();
        return u != null && "admin".equalsIgnoreCase(u.trim());
    }
}
