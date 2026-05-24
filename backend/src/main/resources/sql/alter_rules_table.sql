-- 修改rules表，添加匹配相关字段
ALTER TABLE rules ADD COLUMN match_type VARCHAR(20) COMMENT '匹配类型：关键词/正则/数值区间' AFTER content;
ALTER TABLE rules ADD COLUMN match_content TEXT COMMENT '匹配内容：关键词列表(逗号分隔)/正则表达式/数值阈值' AFTER match_type;
ALTER TABLE rules ADD COLUMN match_logic VARCHAR(50) COMMENT '匹配逻辑：包含任意=违规/全部包含=违规/＜=违规/＞=违规/匹配=违规/不匹配=违规' AFTER match_content;