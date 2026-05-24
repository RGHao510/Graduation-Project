package com.hainan.freeport.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("detection_records")
public class DetectionRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 企业名称
     */
    private String enterpriseName;

    /**
     * 货物名称
     */
    private String goodsName;

    /**
     * HS编码
     */
    private String hsCode;

    /**
     * 原产国/地区
     */
    private String originCountry;

    /**
     * 检测状态：compliant通过，non-compliant不通过
     */
    private String status;

    /**
     * 检测时间
     */
    private LocalDateTime detectTime;

    /**
     * 检测人员
     */
    private String detector;

    /**
     * 本次检测选择的领域（逗号分隔，如：数据出境,存储期限）
     */
    @TableField("detect_fields")
    private String detectFields;

    /**
     * 用户提交的检测材料原文（文本或解析自上传文件）
     */
    @TableField("detect_material")
    private String detectMaterial;

    /**
     * 检测结果详情
     */
    private String details;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 逻辑删除：1删除，0未删除
     */
    private Integer deleted;
}