package com.hainan.freeport.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("rules")
public class Rule implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 规则名称
     */
    private String name;

    /**
     * 规则类别
     */
    private String category;

    /**
     * 规则内容
     */
    private String content;

    /**
     * 匹配类型：关键词/正则/数值区间
     */
    private String matchType;

    /**
     * 匹配内容：关键词列表(逗号分隔)/正则表达式/数值阈值
     */
    private String matchContent;

    /**
     * 匹配逻辑：包含任意=违规/全部包含=违规/＜=违规/＞=违规/匹配=违规/不匹配=违规
     */
    private String matchLogic;

    /**
     * 规则来源
     */
    private String source;

    /**
     * 状态：1启用，0禁用
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 逻辑删除：1删除，0未删除
     */
    private Integer deleted;
}