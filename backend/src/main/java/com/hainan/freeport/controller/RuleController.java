package com.hainan.freeport.controller;

import com.hainan.freeport.entity.Rule;
import com.hainan.freeport.service.RuleService;
import com.hainan.freeport.util.AuthContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/rule")
@CrossOrigin(origins = "*", allowedHeaders = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS})
public class RuleController {

    @Autowired
    private RuleService ruleService;

    /**
     * 提取规则
     * @param file 上传的文件
     * @param policyText 政策文本
     * @return 提取的规则列表
     */
    @PostMapping("/extract")
    public List<Rule> extractRule(@RequestParam(value = "file", required = false) MultipartFile file,
                                  @RequestParam(value = "policyText", required = false) String policyText) {
        requireAdmin();
        System.out.println("收到规则提取请求");
        System.out.println("文件: " + (file != null ? file.getOriginalFilename() : "无"));
        System.out.println("政策文本长度: " + (policyText != null ? policyText.length() : 0));
        
        Map<String, Object> data = new HashMap<>();
        data.put("file", file);
        data.put("policyText", policyText);
        
        List<Rule> rules = ruleService.extractRule(data);
        System.out.println("返回规则数量: " + rules.size());
        return rules;
    }

    /**
     * 获取规则列表
     * @param params 查询参数
     * @return 规则列表
     */
    @GetMapping("/list")
    public List<Rule> getRuleList(@RequestParam Map<String, Object> params) {
        requireAdmin();
        return ruleService.getRuleList(params);
    }

    @GetMapping("/detect-fields")
    public List<String> getDetectFields() {
        if (!AuthContext.hasPermission("detect:check")) {
            throw new RuntimeException("无权限访问该接口");
        }
        return ruleService.getDetectFields();
    }

    /**
     * 新增规则
     * @param rule 规则信息
     * @return 是否新增成功
     */
    @PostMapping("/add")
    public boolean addRule(@RequestBody Rule rule) {
        requireAdmin();
        return ruleService.save(rule);
    }

    /**
     * 编辑规则
     * @param rule 规则信息
     * @return 是否编辑成功
     */
    @PutMapping("/update")
    public boolean updateRule(@RequestBody Rule rule) {
        requireAdmin();
        return ruleService.updateById(rule);
    }

    /**
     * 删除规则
     * @param id 规则ID
     * @return 是否删除成功
     */
    @DeleteMapping("/delete/{id}")
    public boolean deleteRule(@PathVariable Long id) {
        requireAdmin();
        return ruleService.removeById(id);
    }

    /**
     * 更新规则状态
     * @param id 规则ID
     * @param status 状态：1启用，0禁用
     * @return 是否更新成功
     */
    @PutMapping("/status/{id}")
    public boolean updateRuleStatus(@PathVariable Long id, @RequestParam Integer status) {
        requireAdmin();
        return ruleService.updateRuleStatus(id, status);
    }

    private void requireAdmin() {
        if (!AuthContext.hasPermission("rule:manage")) {
            throw new RuntimeException("无权限访问该接口");
        }
    }
}