package com.hainan.freeport.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hainan.freeport.entity.UserEnterpriseBind;

import java.util.List;

public interface UserEnterpriseBindService extends IService<UserEnterpriseBind> {

    List<UserEnterpriseBind> listByUserId(Long userId, String keyword);

    UserEnterpriseBind addBinding(Long userId, String enterpriseName, String enterpriseCode);

    UserEnterpriseBind updateBinding(Long userId, Long bindId, String enterpriseName, String enterpriseCode);

    void removeBinding(Long userId, Long bindId);

    boolean isBound(Long userId, String enterpriseName);
}
