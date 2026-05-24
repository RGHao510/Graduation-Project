package com.hainan.freeport.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hainan.freeport.entity.DetectionRecord;

import java.util.List;
import java.util.Map;

public interface DetectionRecordService extends IService<DetectionRecord> {

    /**
     * 检测合规性
     * @param data 检测参数
     * @return 检测结果
     */
    DetectionRecord detectCompliance(Map<String, Object> data);

    /**
     * 获取检测记录列表
     * @param params 查询参数
     * @return 检测记录列表
     */
    List<DetectionRecord> getRecordList(Map<String, Object> params);

    /**
     * 获取检测记录详情
     * @param id 记录ID
     * @return 检测记录详情
     */
    DetectionRecord getRecordDetail(Long id);

    /**
     * 删除检测记录（逻辑删除）
     */
    void deleteRecord(Long id);

    /**
     * 批量删除检测记录（逻辑删除）
     */
    void deleteRecords(List<Long> ids);
}