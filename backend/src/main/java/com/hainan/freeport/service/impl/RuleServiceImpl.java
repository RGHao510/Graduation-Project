package com.hainan.freeport.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hainan.freeport.entity.Rule;
import com.hainan.freeport.mapper.RuleMapper;
import com.hainan.freeport.service.RuleService;
import com.hainan.freeport.util.ApiUtil;
import com.hainan.freeport.util.FileUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RuleServiceImpl extends ServiceImpl<RuleMapper, Rule> implements RuleService {

    @Autowired
    private ApiUtil apiUtil;

    @Override
    public List<Rule> extractRule(Map<String, Object> data) {
        System.out.println("开始提取规则...");
        List<Rule> rules = new ArrayList<>();
        try {
            // 解析文件或文本
            String policyText = parseInput(data);
            System.out.println("解析后的政策文本长度: " + policyText.length());
            
            // 调用API提取规则
            System.out.println("准备调用API提取规则...");
            List<Map<String, Object>> extractedRules = apiUtil.extractRules(policyText);
            System.out.println("API返回规则数量: " + extractedRules.size());
            
            // 转换为Rule实体并保存
            for (Map<String, Object> ruleData : extractedRules) {
                try {
                    Rule rule = new Rule();
                    String ruleContent = getStringValue(ruleData, "ruleContent", "");
                    String ruleName = getStringValue(ruleData, "name", null);
                    if (ruleName == null || ruleName.isBlank()) {
                        ruleName = getStringValue(ruleData, "ruleName", ruleContent);
                    }
                    rule.setName((ruleName == null || ruleName.isBlank()) ? "未命名规则" : ruleName);

                    String category = getStringValue(ruleData, "field", null);
                    if (category == null || category.isBlank()) {
                        category = getStringValue(ruleData, "category", "其他");
                    }
                    rule.setCategory(category);

                    // 有些模型可能输出 content 字段
                    if (ruleContent == null || ruleContent.isBlank()) {
                        ruleContent = getStringValue(ruleData, "content", "");
                    }
                    rule.setContent(ruleContent);

                    // 匹配配置：优先使用 matchType/matchContent/matchLogic
                    String matchType = getStringValue(ruleData, "matchType", null);
                    String matchContent = getStringValue(ruleData, "matchContent", null);
                    String matchLogic = getStringValue(ruleData, "matchLogic", null);

                    // 如果模型没有提供 matchContent，则尝试从 keywords 补齐
                    if (matchContent == null || matchContent.isBlank()) {
                        Object keywordsObj = ruleData.get("keywords");
                        if (keywordsObj instanceof List<?>) {
                            StringBuilder sb = new StringBuilder();
                            for (Object kw : (List<?>) keywordsObj) {
                                if (kw == null) continue;
                                String s = kw.toString().trim();
                                if (s.isEmpty()) continue;
                                if (sb.length() > 0) sb.append(",");
                                sb.append(s);
                            }
                            matchContent = sb.toString();
                        } else if (keywordsObj != null) {
                            matchContent = keywordsObj.toString();
                        } else {
                            matchContent = "";
                        }
                    }

                    // 如果模型没有提供 matchType，且 matchContent 存在，则默认关键词匹配
                    if (matchType == null || matchType.isBlank()) {
                        matchType = (matchContent != null && !matchContent.isBlank()) ? "关键词" : "关键词";
                    }

                    if (matchLogic == null || matchLogic.isBlank()) {
                        matchLogic = "包含任意=违规";
                    }

                    rule.setMatchType(matchType);
                    rule.setMatchContent(matchContent == null ? "" : matchContent);
                    rule.setMatchLogic(matchLogic);

                    rule.setSource("AI提取");
                    rule.setStatus(1);
                    rule.setCreateTime(LocalDateTime.now());
                    rule.setUpdateTime(LocalDateTime.now());
                    rule.setDeleted(0);
                    rules.add(rule);
                    System.out.println("成功转换规则: " + rule.getName());
                } catch (Exception e) {
                    System.err.println("转换规则时出错: " + e.getMessage());
                    e.printStackTrace();
                }
            }
            
            // 保存到数据库
            if (!rules.isEmpty()) {
                System.out.println("开始保存规则到数据库...");
                boolean saved = saveBatch(rules);
                System.out.println("规则保存" + (saved ? "成功" : "失败") + "，共保存 " + rules.size() + " 条规则");
            }
            
            System.out.println("规则提取完成，共提取 " + rules.size() + " 条规则");
        } catch (Exception e) {
            System.err.println("提取规则时发生错误: " + e.getMessage());
            e.printStackTrace();
            // 抛出运行时异常，让前端能收到错误信息
            throw new RuntimeException("规则提取失败: " + e.getMessage(), e);
        }
        
        return rules;
    }
    
    /**
     * 安全获取字符串值
     */
    private String getStringValue(Map<String, Object> map, String key, String defaultValue) {
        Object value = map.get(key);
        if (value == null) {
            return defaultValue;
        }
        return value.toString();
    }

    /**
     * 解析输入数据
     * @param data 输入数据
     * @return 解析后的文本
     * @throws Exception 解析异常
     */
    private String parseInput(Map<String, Object> data) throws Exception {
        MultipartFile file = (MultipartFile) data.get("file");
        String policyText = (String) data.get("policyText");
        
        if (file != null && !file.isEmpty()) {
            // 获取原始文件名和扩展名
            String originalFilename = file.getOriginalFilename();
            System.out.println("原始文件名: " + originalFilename);
            
            // 提取文件扩展名
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            
            // 创建带扩展名的临时文件
            File tempFile = File.createTempFile("temp", extension);
            file.transferTo(tempFile);
            try {
                System.out.println("临时文件路径: " + tempFile.getAbsolutePath());
                return FileUtil.parseFile(tempFile);
            } finally {
                tempFile.delete();
            }
        } else if (policyText != null && !policyText.isEmpty()) {
            // 直接使用文本
            return policyText;
        } else {
            throw new Exception("请提供文件或文本");
        }
    }

    @Override
    public List<Rule> getRuleList(Map<String, Object> params) {
        QueryWrapper<Rule> wrapper = new QueryWrapper<>();

        Object keywordObj = params.get("keyword");
        if (keywordObj != null) {
            String keyword = keywordObj.toString().trim();
            if (!keyword.isEmpty()) {
                wrapper.and(w -> w.like("name", keyword).or().like("content", keyword));
            }
        }

        Object categoryObj = params.get("category");
        if (categoryObj != null) {
            String category = categoryObj.toString().trim();
            if (!category.isEmpty()) {
                wrapper.eq("category", category);
            }
        }

        return list(wrapper);
    }

    @Override
    public List<String> getDetectFields() {
        QueryWrapper<Rule> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.eq("deleted", 0);
        List<Rule> enabledRules = list(wrapper);
        return enabledRules.stream()
                .map(Rule::getCategory)
                .filter(c -> c != null && !c.trim().isEmpty())
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public boolean updateRuleStatus(Long id, Integer status) {
        Rule rule = getById(id);
        if (rule != null) {
            rule.setStatus(status);
            rule.setUpdateTime(LocalDateTime.now());
            return updateById(rule);
        }
        return false;
    }
}