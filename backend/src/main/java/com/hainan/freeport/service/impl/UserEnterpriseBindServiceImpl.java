package com.hainan.freeport.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hainan.freeport.entity.UserEnterpriseBind;
import com.hainan.freeport.mapper.UserEnterpriseBindMapper;
import com.hainan.freeport.service.UserEnterpriseBindService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserEnterpriseBindServiceImpl extends ServiceImpl<UserEnterpriseBindMapper, UserEnterpriseBind>
        implements UserEnterpriseBindService {

    @Override
    public List<UserEnterpriseBind> listByUserId(Long userId, String keyword) {
        if (userId == null) {
            return List.of();
        }
        QueryWrapper<UserEnterpriseBind> w = new QueryWrapper<>();
        w.eq("user_id", userId).eq("deleted", 0).orderByDesc("id");
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            w.and(x -> x.like("enterprise_name", kw).or().like("enterprise_code", kw));
        }
        return list(w);
    }

    @Override
    public UserEnterpriseBind addBinding(Long userId, String enterpriseName, String enterpriseCode) {
        if (userId == null) {
            throw new RuntimeException("用户未登录");
        }
        if (!StringUtils.hasText(enterpriseName)) {
            throw new RuntimeException("企业名称不能为空");
        }
        String name = enterpriseName.trim();
        QueryWrapper<UserEnterpriseBind> dup = new QueryWrapper<>();
        dup.eq("user_id", userId).eq("deleted", 0).eq("enterprise_name", name);
        if (count(dup) > 0) {
            throw new RuntimeException("该企业已绑定，请勿重复添加");
        }
        UserEnterpriseBind row = new UserEnterpriseBind();
        row.setUserId(userId);
        row.setEnterpriseName(name);
        row.setEnterpriseCode(StringUtils.hasText(enterpriseCode) ? enterpriseCode.trim() : null);
        row.setCreateTime(LocalDateTime.now());
        row.setDeleted(0);
        save(row);
        return row;
    }

    @Override
    public UserEnterpriseBind updateBinding(Long userId, Long bindId, String enterpriseName, String enterpriseCode) {
        if (userId == null || bindId == null) {
            throw new RuntimeException("参数无效");
        }
        if (!StringUtils.hasText(enterpriseName)) {
            throw new RuntimeException("企业名称不能为空");
        }
        UserEnterpriseBind row = getById(bindId);
        if (row == null || (row.getDeleted() != null && row.getDeleted() == 1)) {
            throw new RuntimeException("绑定记录不存在");
        }
        if (!userId.equals(row.getUserId())) {
            throw new RuntimeException("无权编辑该绑定");
        }
        String name = enterpriseName.trim();
        QueryWrapper<UserEnterpriseBind> dup = new QueryWrapper<>();
        dup.eq("user_id", userId).eq("deleted", 0).eq("enterprise_name", name).ne("id", bindId);
        if (count(dup) > 0) {
            throw new RuntimeException("该企业已绑定，请勿重复添加");
        }
        row.setEnterpriseName(name);
        row.setEnterpriseCode(StringUtils.hasText(enterpriseCode) ? enterpriseCode.trim() : null);
        updateById(row);
        return row;
    }

    @Override
    public void removeBinding(Long userId, Long bindId) {
        if (userId == null || bindId == null) {
            throw new RuntimeException("参数无效");
        }
        UserEnterpriseBind row = getById(bindId);
        if (row == null || row.getDeleted() != null && row.getDeleted() == 1) {
            throw new RuntimeException("绑定记录不存在");
        }
        if (!userId.equals(row.getUserId())) {
            throw new RuntimeException("无权解除该绑定");
        }
        row.setDeleted(1);
        updateById(row);
    }

    @Override
    public boolean isBound(Long userId, String enterpriseName) {
        if (userId == null || !StringUtils.hasText(enterpriseName)) {
            return false;
        }
        QueryWrapper<UserEnterpriseBind> w = new QueryWrapper<>();
        w.eq("user_id", userId).eq("deleted", 0).eq("enterprise_name", enterpriseName.trim());
        return count(w) > 0;
    }
}
