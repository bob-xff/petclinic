package com.petclinic.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.entity.ClinicVisit;
import com.petclinic.entity.PetOwner;
import com.petclinic.mapper.ClinicVisitMapper;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.service.VisitService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 门诊就诊单生命周期状态机服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VisitServiceImpl extends ServiceImpl<ClinicVisitMapper, ClinicVisit> implements VisitService {

    private final PetOwnerMapper petOwnerMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean startConsulting(Long visitId, Long doctorId) {
        ClinicVisit visit = getById(visitId);
        if (visit == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "就诊单不存在");
        }
        visit.setStatus(StatusConstant.Visit.CONSULTING);
        if (doctorId != null) {
            visit.setDoctorId(doctorId);
        }
        visit.setStartTime(LocalDateTime.now());
        updateById(visit);
        log.info("就诊单 [{}] 开始门诊接诊", visit.getVisitNo());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean finishConsulting(Long visitId) {
        ClinicVisit visit = getById(visitId);
        if (visit == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "就诊单不存在");
        }
        visit.setStatus(StatusConstant.Visit.TO_PAY);
        updateById(visit);
        log.info("就诊单 [{}] 接诊开单完毕，流转至待缴费 (先诊后付 规则7)", visit.getVisitNo());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeVisit(Long visitId) {
        ClinicVisit visit = getById(visitId);
        if (visit == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "就诊单不存在");
        }
        visit.setStatus(StatusConstant.Visit.FINISHED);
        visit.setFinishTime(LocalDateTime.now());
        updateById(visit);
        log.info("就诊单 [{}] 门诊全流程完成闭环", visit.getVisitNo());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markMissed(Long visitId) {
        ClinicVisit visit = getById(visitId);
        if (visit == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "就诊单不存在");
        }
        visit.setStatus(StatusConstant.Visit.MISSED);
        updateById(visit);

        // 规则2: 爽约累加，累计达 2 次自动限制预约 7 天
        if (visit.getOwnerId() != null) {
            PetOwner owner = petOwnerMapper.selectById(visit.getOwnerId());
            if (owner != null) {
                int count = owner.getMissedCount() != null ? owner.getMissedCount() + 1 : 1;
                owner.setMissedCount(count);
                if (count >= 2) {
                    owner.setRestrictExpireTime(LocalDateTime.now().plusDays(7));
                    log.warn("客户 [{}] 累计爽约达 {} 次，系统自动限约 7 天", owner.getId(), count);
                }
                petOwnerMapper.updateById(owner);
            }
        }
        return true;
    }
}
