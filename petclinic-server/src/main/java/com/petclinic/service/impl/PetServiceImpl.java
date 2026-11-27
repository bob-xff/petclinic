package com.petclinic.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.entity.PetInfo;
import com.petclinic.mapper.PetInfoMapper;
import com.petclinic.service.PetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * 宠物档案管理服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PetServiceImpl extends ServiceImpl<PetInfoMapper, PetInfo> implements PetService {

    @Override
    public List<PetInfo> getByOwnerId(Long ownerId) {
        return lambdaQuery()
                .eq(PetInfo::getOwnerId, ownerId)
                .orderByDesc(PetInfo::getId)
                .list();
    }

    @Override
    public IPage<PetInfo> getPetPage(int pageNum, int pageSize, String keyword) {
        return getOwnerPetPage(null, pageNum, pageSize, keyword);
    }

    @Override
    public IPage<PetInfo> getOwnerPetPage(Long ownerId, int pageNum, int pageSize, String keyword) {
        Page<PetInfo> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PetInfo> query = new LambdaQueryWrapper<>();
        if (ownerId != null) {
            query.eq(PetInfo::getOwnerId, ownerId);
        }
        if (StrUtil.isNotBlank(keyword)) {
            query.and(w -> w.like(PetInfo::getName, keyword)
                    .or().like(PetInfo::getBreed, keyword)
                    .or().like(PetInfo::getSpecies, keyword));
        }
        query.orderByDesc(PetInfo::getId);
        return page(page, query);
    }

    @Override
    public boolean updateWeight(Long petId, BigDecimal weight) {
        return lambdaUpdate()
                .set(PetInfo::getWeight, weight)
                .eq(PetInfo::getId, petId)
                .update();
    }
}
