package com.hainan.freeport.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hainan.freeport.entity.Rule;

import java.util.List;
import java.util.Map;

public interface RuleService extends IService<Rule> {

    /**
     * 提取规则
     * @param data 提取规则的参数
     * @return 提取的规则列表
     */
    List<Rule> extractRule(Map<String, Object> data);

    /**
     * 获取规则列表
     * @param params 查询参数
     * @return 规则列表
     */
    List<Rule> getRuleList(Map<String, Object> params);

    /**
     * 获取可用于合规检测的领域列表（来源于已启用规则的 category）
     */
    List<String> getDetectFields();

    /**
     * 更新规则状态
     * @param id 规则ID
     * @param status 状态：1启用，0禁用
     * @return 是否更新成功
     */
    boolean updateRuleStatus(Long id, Integer status);
}