package com.petclinic.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.entity.PetInfo;
import com.petclinic.entity.PetOwner;
import com.petclinic.entity.SysUser;
import com.petclinic.mapper.PetInfoMapper;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.mapper.SysUserMapper;
import com.petclinic.service.OwnerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 宠物主客户管理服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OwnerServiceImpl extends ServiceImpl<PetOwnerMapper, PetOwner> implements OwnerService {

    private final SysUserMapper sysUserMapper;
    private final PetInfoMapper petInfoMapper;

    @Override
    public IPage<PetOwner> getOwnerPage(int pageNum, int pageSize, String keyword) {
        Page<PetOwner> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PetOwner> queryWrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(keyword)) {
            queryWrapper.and(w -> w.like(PetOwner::getAddress, keyword)
                    .or().like(PetOwner::getEmergencyContact, keyword)
                    .or().like(PetOwner::getEmergencyPhone, keyword));
        }
        queryWrapper.orderByDesc(PetOwner::getId);
        IPage<PetOwner> resultPage = page(page, queryWrapper);
        for (PetOwner owner : resultPage.getRecords()) {
            if (owner.getUserId() != null) {
                SysUser user = sysUserMapper.selectById(owner.getUserId());
                if (user != null) {
                    owner.setName(user.getRealName());
                    owner.setPhone(user.getPhone());
                }
            }
            owner.setPets(petInfoMapper.selectList(
                    new LambdaQueryWrapper<PetInfo>().eq(PetInfo::getOwnerId, owner.getId())
            ));
        }
        return resultPage;
    }

    @Override
    public PetOwner getByPhone(String phone) {
        if (StrUtil.isBlank(phone)) {
            return null;
        }
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getPhone, phone));
        if (user == null) {
            return null;
        }
        PetOwner owner = getOne(new LambdaQueryWrapper<PetOwner>().eq(PetOwner::getUserId, user.getId()));
        if (owner != null) {
            owner.setName(user.getRealName());
            owner.setPhone(user.getPhone());
        }
        return owner;
    }

    @Override
    public boolean checkMissedRestriction(Long ownerId) {
        if (ownerId == null) {
            return false;
        }
        PetOwner owner = getById(ownerId);
        if (owner == null) {
            return false;
        }
        if (owner.getRestrictExpireTime() != null && owner.getRestrictExpireTime().isAfter(LocalDateTime.now())) {
            return true; // 处于限约期
        }
        if (owner.getMissedCount() != null && owner.getMissedCount() >= 2) {
            owner.setRestrictExpireTime(LocalDateTime.now().plusDays(7));
            updateById(owner);
            return true;
        }
        return false;
    }
}
