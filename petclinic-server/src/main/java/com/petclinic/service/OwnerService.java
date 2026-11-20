package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.PetOwner;

/**
 * 宠物主客户管理服务接口
 */
public interface OwnerService extends IService<PetOwner> {

    /**
     * 分页查询客户列表
     */
    IPage<PetOwner> getOwnerPage(int pageNum, int pageSize, String keyword);

    /**
     * 根据手机号查询客户
     */
    PetOwner getByPhone(String phone);

    /**
     * 校验客户爽约状态 (规则2: 爽约2次限制预约7天)
     */
    boolean checkMissedRestriction(Long ownerId);
}
