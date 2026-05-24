package com.hainan.freeport.config;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hainan.freeport.entity.SysUser;
import com.hainan.freeport.service.SysUserService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

@Configuration
public class DefaultUserInitializer {

    @Bean
    public CommandLineRunner initDefaultUsers(SysUserService sysUserService, JdbcTemplate jdbcTemplate) {
        return args -> {
            ensurePermissionsColumn(jdbcTemplate);
            ensureDetectFieldsColumn(jdbcTemplate);
            ensureDetectMaterialColumn(jdbcTemplate);
            ensureUserEnterpriseBindTable(jdbcTemplate);

            ensureUser(sysUserService, "admin", "123456", "admin", "系统管理员", "技术部");
            ensureUser(sysUserService, "enterprise1", "123456", "enterprise", "企业用户", "业务部");
        };
    }

    private void ensurePermissionsColumn(JdbcTemplate jdbcTemplate) {
        // 避免因为表结构缺失 permissions 字段导致 MyBatis/保存异常
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'permissions'",
                Integer.class
        );
        if (exists == null || exists == 0) {
            jdbcTemplate.execute("ALTER TABLE sys_user ADD COLUMN permissions TEXT NULL");
        }
    }

    private void ensureDetectFieldsColumn(JdbcTemplate jdbcTemplate) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'detection_records' AND column_name = 'detect_fields'",
                Integer.class
        );
        if (exists == null || exists == 0) {
            jdbcTemplate.execute("ALTER TABLE detection_records ADD COLUMN detect_fields VARCHAR(500) NULL COMMENT '检测领域（逗号分隔）'");
        }
    }

    private void ensureDetectMaterialColumn(JdbcTemplate jdbcTemplate) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'detection_records' AND column_name = 'detect_material'",
                Integer.class
        );
        if (exists == null || exists == 0) {
            jdbcTemplate.execute("ALTER TABLE detection_records ADD COLUMN detect_material MEDIUMTEXT NULL COMMENT '检测材料原文'");
        }
    }

    private void ensureUserEnterpriseBindTable(JdbcTemplate jdbcTemplate) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'user_enterprise_bind'",
                Integer.class
        );
        if (exists == null || exists == 0) {
            jdbcTemplate.execute(
                    "CREATE TABLE user_enterprise_bind ("
                            + "id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键',"
                            + "user_id BIGINT(20) NOT NULL COMMENT '用户ID',"
                            + "enterprise_name VARCHAR(255) NOT NULL COMMENT '企业名称',"
                            + "enterprise_code VARCHAR(100) NULL COMMENT '企业编号',"
                            + "create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',"
                            + "deleted INT(1) DEFAULT 0 COMMENT '逻辑删除',"
                            + "PRIMARY KEY (id),"
                            + "KEY idx_ueb_user (user_id, deleted)"
                            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户企业绑定'"
            );
        }
    }

    private void ensureUser(SysUserService service, String username, String password, String role, String position, String department) {
        QueryWrapper<SysUser> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username).eq("deleted", 0);
        SysUser exist = service.getOne(wrapper);
        if (exist != null) {
            // 兼容旧数据：角色可能是中文，统一写成权限判断使用的值
            if (!role.equalsIgnoreCase(exist.getRole())) {
                exist.setRole(role);
                exist.setUpdateTime(LocalDateTime.now());
                service.updateById(exist);
            }

            // 补齐权限字段（避免历史数据 permissions 为空导致鉴权失效）
            if (exist.getPermissions() == null || exist.getPermissions().trim().isEmpty()) {
                exist.setPermissions(defaultPermissionsByRole(role));
                exist.setUpdateTime(LocalDateTime.now());
                service.updateById(exist);
            }
            return;
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(username + "@example.com");
        user.setDepartment(department);
        user.setPosition(position);
        user.setRole(role);
        user.setPermissions(defaultPermissionsByRole(role));
        user.setStatus(1);
        user.setDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        service.save(user);
    }

    private String defaultPermissionsByRole(String role) {
        if (role == null) return "";
        if ("admin".equalsIgnoreCase(role) || role.toLowerCase().contains("管理员")) {
            return String.join(",",
                    "rule:extract",
                    "rule:manage",
                    "detect:check",
                    "record:list",
                    "user:profile",
                    "user:manage"
            );
        }
        // enterprise 默认：只能检测 + 查看自己的记录 + 个人中心
        return String.join(",",
                "detect:check",
                "record:list",
                "user:profile"
        );
    }
}
