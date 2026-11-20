package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.PetInfo;

import java.util.List;

/**
 * 宠物档案管理服务接口
 */
public interface PetService extends IService<PetInfo> {

    /**
     * 根据宠物主 ID 获取其所有关联宠物
     */
    List<PetInfo> getByOwnerId(Long ownerId);

    /**
     * 分页查询宠物档案
     */
    IPage<PetInfo> getPetPage(int pageNum, int pageSize, String keyword);

    /**
     * 更新宠物最新体重记录
     */
    boolean updateWeight(Long petId, java.math.BigDecimal weight);
}
