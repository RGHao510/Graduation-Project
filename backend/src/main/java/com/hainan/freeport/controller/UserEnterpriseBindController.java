package com.hainan.freeport.controller;

import com.hainan.freeport.entity.UserEnterpriseBind;
import com.hainan.freeport.service.UserEnterpriseBindService;
import com.hainan.freeport.util.AuthContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user/enterprise-bindings")
@CrossOrigin(origins = "*", allowedHeaders = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS})
public class UserEnterpriseBindController {

    @Autowired
    private UserEnterpriseBindService userEnterpriseBindService;

    @GetMapping
    public List<UserEnterpriseBind> listMine(@RequestParam(value = "keyword", required = false) String keyword) {
        if (!AuthContext.hasPermission("user:enterprise-bind")) {
            throw new RuntimeException("无权限访问");
        }
        Long uid = AuthContext.userId();
        if (uid == null) {
            throw new RuntimeException("用户未登录");
        }
        return userEnterpriseBindService.listByUserId(uid, keyword);
    }

    @PostMapping
    public UserEnterpriseBind add(@RequestBody Map<String, String> body) {
        if (!AuthContext.hasPermission("user:enterprise-bind")) {
            throw new RuntimeException("无权限访问");
        }
        Long uid = AuthContext.userId();
        String name = body.get("enterpriseName");
        String code = body.get("enterpriseCode");
        return userEnterpriseBindService.addBinding(uid, name, code);
    }

    @PutMapping("/{id}")
    public UserEnterpriseBind update(@PathVariable Long id, @RequestBody Map<String, String> body) {
        if (!AuthContext.hasPermission("user:enterprise-bind")) {
            throw new RuntimeException("无权限访问");
        }
        Long uid = AuthContext.userId();
        String name = body.get("enterpriseName");
        String code = body.get("enterpriseCode");
        return userEnterpriseBindService.updateBinding(uid, id, name, code);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> remove(@PathVariable Long id) {
        if (!AuthContext.hasPermission("user:enterprise-bind")) {
            throw new RuntimeException("无权限访问");
        }
        Long uid = AuthContext.userId();
        userEnterpriseBindService.removeBinding(uid, id);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "已解除绑定");
        return res;
    }
}
