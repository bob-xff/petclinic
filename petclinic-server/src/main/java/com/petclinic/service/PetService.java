package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.PetInfo;

import java.math.BigDecimal;
import java.util.List;

/**
 * 宠物档案管理服务接口
 */
public interface PetService extends IService<PetInfo> {

    List<PetInfo> getByOwnerId(Long ownerId);

    IPage<PetInfo> getPetPage(int pageNum, int pageSize, String keyword);

    IPage<PetInfo> getOwnerPetPage(Long ownerId, int pageNum, int pageSize, String keyword);

    boolean updateWeight(Long petId, BigDecimal weight);
}
