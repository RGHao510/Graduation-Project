-- 创建数据库
CREATE DATABASE IF NOT EXISTS freeport_compliance DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 使用数据库
USE freeport_compliance;

-- 创建规则表
CREATE TABLE IF NOT EXISTS rules (
    id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '规则ID',
    name VARCHAR(255) NOT NULL COMMENT '规则名称',
    category VARCHAR(100) NOT NULL COMMENT '规则类别',
    content TEXT NOT NULL COMMENT '规则内容',
    source VARCHAR(255) COMMENT '规则来源',
    status INT(1) DEFAULT 1 COMMENT '状态：1启用，0禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT(1) DEFAULT 0 COMMENT '逻辑删除：1删除，0未删除',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合规规则表';

-- 创建检测记录表
CREATE TABLE IF NOT EXISTS detection_records (
    id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    enterprise_name VARCHAR(255) NOT NULL COMMENT '企业名称',
    goods_name VARCHAR(255) NOT NULL COMMENT '货物名称',
    hs_code VARCHAR(50) COMMENT 'HS编码',
    origin_country VARCHAR(100) COMMENT '原产国/地区',
    status VARCHAR(50) NOT NULL COMMENT '检测状态：compliant通过，non-compliant不通过',
    detect_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '检测时间',
    detector VARCHAR(100) COMMENT '检测人员',
    detect_fields VARCHAR(500) COMMENT '检测领域（逗号分隔）',
    detect_material MEDIUMTEXT COMMENT '检测材料原文',
    details TEXT COMMENT '检测结果详情',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted INT(1) DEFAULT 0 COMMENT '逻辑删除：1删除，0未删除',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='检测记录表';

-- 用户企业绑定（合规检测下拉框数据来源）
CREATE TABLE IF NOT EXISTS user_enterprise_bind (
    id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT(20) NOT NULL COMMENT '用户ID',
    enterprise_name VARCHAR(255) NOT NULL COMMENT '企业名称',
    enterprise_code VARCHAR(100) NULL COMMENT '企业编号',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted INT(1) DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_ueb_user (user_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户企业绑定';

-- 创建用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(100) NOT NULL COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    email VARCHAR(100) COMMENT '邮箱',
    phone VARCHAR(20) COMMENT '手机号',
    department VARCHAR(100) COMMENT '部门',
    position VARCHAR(100) COMMENT '职位',
    role VARCHAR(50) NOT NULL COMMENT '角色',
    status INT(1) DEFAULT 1 COMMENT '状态：1启用，0禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT(1) DEFAULT 0 COMMENT '逻辑删除：1删除，0未删除',
    PRIMARY KEY (id),
    UNIQUE KEY idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 插入默认用户数据
INSERT INTO sys_user (username, password, email, department, position, role) VALUES
('admin', '123456', 'admin@example.com', '技术部', '系统管理员', 'admin'),
('enterprise1', '123456', 'enterprise1@example.com', '业务部', '企业用户', 'enterprise');

-- 插入默认规则数据
INSERT INTO rules (name, category, content, source) VALUES
('零关税政策', 'tariff', '对原产于海南自由贸易港的货物，实行零关税政策。', '海南自贸港政策文件'),
('个人所得税优惠', 'tax_incentive', '对在海南自由贸易港工作的高端人才和紧缺人才，其个人所得税实际税负超过15%的部分予以免征。', '海南自贸港政策文件'),
('贸易管制清单', 'trade_control', '对列入限制进出口货物清单的商品，实行许可证管理。', '海南自贸港政策文件'),
('海关监管要求', 'customs_supervision', '进出口货物必须符合海关监管要求，如实申报。', '海南自贸港政策文件');