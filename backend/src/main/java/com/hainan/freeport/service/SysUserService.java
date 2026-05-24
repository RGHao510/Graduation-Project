package com.hainan.freeport.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hainan.freeport.entity.SysUser;

public interface SysUserService extends IService<SysUser> {

    /**
     * 根据用户名获取用户信息
     * @param username 用户名
     * @return 用户信息
     */
    SysUser getUserByUsername(String username);

    /**
     * 更新用户信息
     * @param user 用户信息
     * @return 是否更新成功
     */
    boolean updateUser(SysUser user);

    /**
     * 修改密码
     * @param id 用户ID
     * @param oldPassword 原密码
     * @param newPassword 新密码
     * @return 是否修改成功
     */
    boolean changePassword(Long id, String oldPassword, String newPassword);
}