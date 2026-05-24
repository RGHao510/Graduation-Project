package com.hainan.freeport.config;

import com.hainan.freeport.entity.SysUser;
import com.hainan.freeport.service.SysUserService;
import com.hainan.freeport.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.HashMap;
import java.util.Map;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final SysUserService sysUserService;

    public AuthInterceptor(JwtUtil jwtUtil, SysUserService sysUserService) {
        this.jwtUtil = jwtUtil;
        this.sysUserService = sysUserService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeUnauthorized(response, "未登录或Token缺失");
            return false;
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtUtil.parseClaims(token);
            Long uid = null;
            Object uidObj = claims.get("uid");
            if (uidObj instanceof Integer) {
                uid = ((Integer) uidObj).longValue();
            } else if (uidObj instanceof Long) {
                uid = (Long) uidObj;
            } else if (uidObj != null) {
                uid = Long.parseLong(uidObj.toString());
            }

            SysUser dbUser = uid == null ? null : sysUserService.getById(uid);
            if (dbUser == null || (dbUser.getDeleted() != null && dbUser.getDeleted() == 1)) {
                writeUnauthorized(response, "用户不存在或已删除");
                return false;
            }
            if (dbUser.getStatus() != null && dbUser.getStatus() == 0) {
                writeUnauthorized(response, "账户已禁用");
                return false;
            }

            request.setAttribute("auth_user_id", dbUser.getId());
            request.setAttribute("auth_username", dbUser.getUsername());
            request.setAttribute("auth_role", dbUser.getRole());
            request.setAttribute("auth_permissions", dbUser.getPermissions());
            return true;
        } catch (Exception e) {
            writeUnauthorized(response, "Token无效或已过期");
            return false;
        }
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = new HashMap<>();
        body.put("code", 401);
        body.put("success", false);
        body.put("message", message);
        response.getWriter().write("{\"code\":401,\"success\":false,\"message\":\"" + message + "\"}");
    }
}
