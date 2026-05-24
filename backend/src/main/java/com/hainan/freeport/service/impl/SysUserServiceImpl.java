package com.hainan.freeport.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hainan.freeport.entity.SysUser;
import com.hainan.freeport.mapper.SysUserMapper;
import com.hainan.freeport.service.SysUserService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    @Override
    public SysUser getUserByUsername(String username) {
        QueryWrapper<SysUser> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        return getOne(wrapper);
    }

    @Override
    public boolean updateUser(SysUser user) {
        user.setUpdateTime(LocalDateTime.now());
        return updateById(user);
    }

    @Override
    public boolean changePassword(Long id, String oldPassword, String newPassword) {
        SysUser user = getById(id);
        if (user != null && oldPassword.equals(user.getPassword())) {
            user.setPassword(newPassword);
            user.setUpdateTime(LocalDateTime.now());
            return updateById(user);
        }
        return false;
    }
}