package com.hainan.freeport.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hainan.freeport.entity.SysUser;
import com.hainan.freeport.service.SysUserService;
import com.hainan.freeport.util.AuthContext;
import com.hainan.freeport.util.CaptchaStore;
import com.hainan.freeport.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/user")
@CrossOrigin(origins = "*", allowedHeaders = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS})
public class SysUserController {

    @Autowired
    private SysUserService sysUserService;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private CaptchaStore captchaStore;

    @GetMapping("/captcha")
    public Map<String, String> getCaptcha() {
        return captchaStore.createMathCaptcha();
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> data) {
        String username = data.get("username") == null ? "" : data.get("username").trim();
        String password = data.get("password") == null ? "" : data.get("password").trim();
        String captchaId = data.get("captchaId");
        String captchaCode = data.get("captchaCode");

        if (!captchaStore.verify(captchaId, captchaCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "验证码错误或已过期");
        }

        QueryWrapper<SysUser> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username).eq("deleted", 0);
        SysUser user = sysUserService.getOne(wrapper);
        if (user == null || !user.getPassword().equals(password)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账户已禁用");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole(), user.getPermissions());
        Map<String, Object> res = new HashMap<>();
        res.put("token", token);
        res.put("user", sanitizeUser(user));
        return res;
    }

    /**
     * 用户注册（默认注册为企业用户）
     */
    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> data) {
        String username = data.get("username") == null ? "" : data.get("username").trim();
        String password = data.get("password") == null ? "" : data.get("password").trim();
        String confirmPassword = data.get("confirmPassword") == null ? "" : data.get("confirmPassword").trim();
        String email = data.get("email") == null ? "" : data.get("email").trim();
        String phone = data.get("phone") == null ? "" : data.get("phone").trim();
        String department = data.get("department") == null ? "" : data.get("department").trim();
        String position = data.get("position") == null ? "" : data.get("position").trim();

        if (username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名不能为空");
        }
        if (password.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码不能为空");
        }
        if (!password.equals(confirmPassword)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "两次输入密码不一致");
        }

        QueryWrapper<SysUser> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username).eq("deleted", 0);
        SysUser exist = sysUserService.getOne(wrapper);
        if (exist != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "已有相同账号，请联系管理员");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(email);
        user.setPhone(phone);
        user.setDepartment(department);
        user.setPosition(position);
        // 注册默认企业用户角色；后续前端/权限判断会把 enterprise 归一
        user.setRole("enterprise");
        user.setPermissions(defaultPermissionsByRole("enterprise"));
        user.setStatus(1);
        user.setDeleted(0);
        user.setCreateTime(java.time.LocalDateTime.now());
        user.setUpdateTime(java.time.LocalDateTime.now());

        sysUserService.save(user);

        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("user", sanitizeUser(user));
        return res;
    }

    // ========== 管理员用户管理 ==========

    @GetMapping("/admin/users")
    public java.util.List<SysUser> adminListUsers() {
        requirePermission("user:manage");
        return sysUserService.list().stream().map(this::sanitizeUser).toList();
    }

    @PostMapping("/admin/users")
    public Map<String, Object> adminCreateUser(@RequestBody Map<String, Object> data) {
        requirePermission("user:manage");

        String username = data.get("username") == null ? "" : data.get("username").toString().trim();
        String password = data.get("password") == null ? "" : data.get("password").toString().trim();
        if (username.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名不能为空");
        if (password.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码不能为空");

        QueryWrapper<SysUser> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username).eq("deleted", 0);
        SysUser exist = sysUserService.getOne(wrapper);
        if (exist != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名已存在");

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail((String) data.getOrDefault("email", ""));
        user.setPhone((String) data.getOrDefault("phone", ""));
        user.setDepartment((String) data.getOrDefault("department", ""));
        user.setPosition((String) data.getOrDefault("position", ""));
        user.setStatus((Integer) data.getOrDefault("status", 1));
        user.setDeleted(0);
        user.setCreateTime(java.time.LocalDateTime.now());
        user.setUpdateTime(java.time.LocalDateTime.now());

        String requestedRole = data.get("role") == null ? "enterprise" : data.get("role").toString().trim();
        String role = enforceRoleByUsername(username, requestedRole);
        user.setRole(role);
        String permissions = extractPermissions(data, role);
        user.setPermissions(enforcePermissionsByUsername(username, permissions, role));

        sysUserService.save(user);

        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("user", sanitizeUser(user));
        return res;
    }

    @PutMapping("/admin/users/{id}")
    public boolean adminUpdateUser(@PathVariable Long id, @RequestBody Map<String, Object> data) {
        requirePermission("user:manage");
        SysUser user = sysUserService.getById(id);
        if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");

        Object passwordObj = data.get("password");
        if (passwordObj != null) {
            String newPassword = passwordObj.toString().trim();
            if (!newPassword.isEmpty()) {
                user.setPassword(newPassword);
            }
        }

        Object usernameObj = data.get("username");
        if (usernameObj != null) user.setUsername(usernameObj.toString().trim());
        if (data.get("email") != null) user.setEmail(data.get("email").toString().trim());
        if (data.get("phone") != null) user.setPhone(data.get("phone").toString().trim());
        if (data.get("department") != null) user.setDepartment(data.get("department").toString().trim());
        if (data.get("position") != null) user.setPosition(data.get("position").toString().trim());
        if (data.get("status") != null) user.setStatus(Integer.parseInt(data.get("status").toString()));

        String requestedRole = data.get("role") == null ? user.getRole() : data.get("role").toString().trim();
        String role = enforceRoleByUsername(user.getUsername(), requestedRole);
        user.setRole(role);
        String permissions = extractPermissions(data, role);
        user.setPermissions(enforcePermissionsByUsername(user.getUsername(), permissions, role));

        user.setUpdateTime(java.time.LocalDateTime.now());
        return sysUserService.updateById(user);
    }

    @DeleteMapping("/admin/users/{id}")
    public boolean adminDeleteUser(@PathVariable Long id) {
        requirePermission("user:manage");
        SysUser user = sysUserService.getById(id);
        if (user == null) return false;
        user.setDeleted(1);
        user.setUpdateTime(java.time.LocalDateTime.now());
        return sysUserService.updateById(user);
    }

    private void requirePermission(String permission) {
        // 终端管理员唯一账号：admin
        if (!AuthContext.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限访问");
        }
    }

    private String extractPermissions(Map<String, Object> data, String fallbackRole) {
        Object permissionsObj = data.get("permissions");
        if (permissionsObj == null) return defaultPermissionsByRole(fallbackRole);
        if (permissionsObj instanceof java.util.List<?> list) {
            return list.stream().filter(x -> x != null).map(x -> x.toString().trim()).filter(s -> !s.isEmpty()).collect(java.util.stream.Collectors.joining(","));
        }
        String p = permissionsObj.toString().trim();
        if (p.isEmpty()) return defaultPermissionsByRole(fallbackRole);
        return p;
    }

    private String enforceRoleByUsername(String username, String requestedRole) {
        if (username != null && "admin".equalsIgnoreCase(username.trim())) {
            return "admin";
        }
        return "enterprise";
    }

    private String enforcePermissionsByUsername(String username, String permissions, String roleForDefault) {
        if (username != null && "admin".equalsIgnoreCase(username.trim())) {
            return (permissions == null || permissions.isBlank()) ? defaultPermissionsByRole("admin") : permissions;
        }
        String source = (permissions == null || permissions.isBlank()) ? defaultPermissionsByRole(roleForDefault) : permissions;
        return java.util.Arrays.stream(source.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty() && !"user:manage".equalsIgnoreCase(s))
                .collect(java.util.stream.Collectors.joining(","));
    }

    private String defaultPermissionsByRole(String role) {
        if (role == null) return "";
        if ("admin".equalsIgnoreCase(role) || role.toLowerCase().contains("管理员")) {
            return String.join(",",
                    "rule:extract",
                    "rule:manage",
                    "detect:check",
                    "record:list",
                    "record:view-all",
                    "user:profile",
                    "user:enterprise-bind",
                    "user:change-password",
                    "user:manage"
            );
        }
        return String.join(",",
                "detect:check",
                "record:list",
                "user:profile",
                "user:enterprise-bind",
                "user:change-password"
        );
    }

    /**
     * 获取用户信息
     * @return 用户信息
     */
    @GetMapping("/info")
    public SysUser getUserInfo() {
        Long uid = AuthContext.userId();
        if (uid == null) throw new RuntimeException("未登录");
        SysUser user = sysUserService.getById(uid);
        if (user == null) throw new RuntimeException("用户不存在");
        return sanitizeUser(user);
    }

    /**
     * 更新用户信息
     * @param user 用户信息
     * @return 是否更新成功
     */
    @PutMapping("/update")
    public boolean updateUser(@RequestBody SysUser user) {
        if (!AuthContext.hasPermission("user:profile")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限访问");
        }
        Long uid = AuthContext.userId();
        if (uid == null) throw new RuntimeException("未登录");
        // 普通用户只能改自己，管理员可改任意用户
        if (!AuthContext.isAdmin()) {
            user.setId(uid);
            user.setRole(null);
            user.setStatus(null);
        }
        return sysUserService.updateUser(user);
    }

    /**
     * 修改密码
     * @param data 密码信息
     * @return 是否修改成功
     */
    @PutMapping("/password")
    public boolean changePassword(@RequestBody Map<String, String> data) {
        if (!AuthContext.hasPermission("user:change-password")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限访问");
        }
        Long id = AuthContext.userId();
        if (id == null) throw new RuntimeException("未登录");
        String oldPassword = data.get("oldPassword");
        String newPassword = data.get("newPassword");
        return sysUserService.changePassword(id, oldPassword, newPassword);
    }

    private SysUser sanitizeUser(SysUser user) {
        user.setPassword(null);
        return user;
    }
}