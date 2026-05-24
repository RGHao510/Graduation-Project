package com.hainan.freeport.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.volcengine.ark.runtime.model.completion.chat.ChatCompletionRequest;
import com.volcengine.ark.runtime.model.completion.chat.ChatCompletionResult;
import com.volcengine.ark.runtime.model.completion.chat.ChatMessage;
import com.volcengine.ark.runtime.model.completion.chat.ChatMessageRole;
import com.volcengine.ark.runtime.service.ArkService;
import okhttp3.ConnectionPool;
import okhttp3.Dispatcher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class ApiUtil {

    @Value("${ai.api-key}")
    private String apiKey;

    @Value("${ai.base-url:https://ark.cn-beijing.volces.com/api/v3}")
    private String baseUrl;

    private ArkService arkService;
    private final ObjectMapper objectMapper;

    public ApiUtil() {
        this.objectMapper = new ObjectMapper();
    }

    public void init() {
        System.out.println("初始化火山引擎API服务...");
        System.out.println("API Key: " + (apiKey != null ? apiKey.substring(0, 8) + "..." : "null"));
        System.out.println("Base URL: " + baseUrl);
        
        ConnectionPool connectionPool = new ConnectionPool(5, 1, TimeUnit.SECONDS);
        Dispatcher dispatcher = new Dispatcher();
        
        this.arkService = ArkService.builder()
                .dispatcher(dispatcher)
                .connectionPool(connectionPool)
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .build();
        System.out.println("火山引擎API服务初始化完成");
    }

    /**
     * 调用豆包大模型API提取规则
     * @param policyText 政策文本
     * @return 提取的规则列表
     * @throws Exception API调用异常
     */
    public List<Map<String, Object>> extractRules(String policyText) throws Exception {
        System.out.println("开始调用火山引擎API提取规则...");
        System.out.println("政策文本长度: " + policyText.length());
        
        if (arkService == null) {
            init();
        }
        
        String prompt = "你是海南自贸港数字加工贸易政策专家，请从以下文本中提取合规规则，输出JSON格式数组，每个规则包含字段：ruleContent（规则内容）、field（适用领域：数据出境/存储期限/加工增值）、keywords（违规关键词数组）、suggestion（整改建议）。\n\n同时为每条规则添加匹配配置字段：\n1. matchType（仅可选：关键词/正则/数值区间）\n2. matchContent（对应类型的内容，关键词用逗号分隔，数值区间填阈值，正则填表达式）\n3. matchLogic（对应类型的逻辑：\n   - 关键词：包含任意=违规/全部包含=违规\n   - 正则：匹配=违规/不匹配=违规\n   - 数值区间：＜=违规/＞=违规/＜=合规/＞=合规）\n\n请确保输出的JSON格式正确，与rules表字段对应。文本：" + policyText;

        System.out.println("准备发送请求到火山引擎API...");
        try {
            // 创建消息列表
            final List<ChatMessage> messages = new ArrayList<>();
            final ChatMessage userMessage = ChatMessage.builder()
                    .role(ChatMessageRole.USER)
                    .content(prompt)
                    .build();
            messages.add(userMessage);

            // 创建请求
            ChatCompletionRequest chatCompletionRequest = ChatCompletionRequest.builder()
                    .model("doubao-seed-2-0-pro-260215")
                    .messages(messages)
                    .build();

            System.out.println("正在调用火山引擎API...");
            // 调用API
            ChatCompletionResult result = arkService.createChatCompletion(chatCompletionRequest);
            System.out.println("火山引擎API调用成功，开始解析响应...");
            
            // 处理响应
            if (result != null && result.getChoices() != null && !result.getChoices().isEmpty()) {
                String content = result.getChoices().get(0).getMessage().getContent().toString();
                System.out.println("API返回的原始内容: " + content);
                
                // 清理可能的markdown代码块标记
                if (content.contains("```json")) {
                    content = content.replace("```json", "").replace("```", "").trim();
                } else if (content.contains("```")) {
                    content = content.replace("```", "").trim();
                }
                
                System.out.println("清理后的内容: " + content);
                
                // 解析JSON格式的内容
                try {
                    JsonNode rulesNode = objectMapper.readTree(content);
                    if (rulesNode.isArray()) {
                        List<Map<String, Object>> rules = objectMapper.treeToValue(rulesNode, List.class);
                        System.out.println("成功提取规则，规则数量: " + rules.size());
                        return rules;
                    } else {
                        // 如果不是数组，包装成数组
                        List<Map<String, Object>> rules = new ArrayList<>();
                        Map<String, Object> rule = objectMapper.treeToValue(rulesNode, Map.class);
                        rules.add(rule);
                        System.out.println("成功提取规则，规则数量: " + rules.size());
                        return rules;
                    }
                } catch (Exception e) {
                    throw new Exception("解析API返回的规则失败: " + e.getMessage() + "，返回内容: " + content);
                }
            } else {
                throw new Exception("API响应中没有输出内容");
            }
        } catch (Exception e) {
            System.err.println("API调用失败: " + e.getMessage());
            e.printStackTrace();
            throw new Exception("API调用失败: " + e.getMessage());
        }
    }
}
