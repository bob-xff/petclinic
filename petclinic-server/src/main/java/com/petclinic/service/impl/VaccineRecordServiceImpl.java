package com.petclinic.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.entity.PetInfo;
import com.petclinic.entity.PetOwner;
import com.petclinic.entity.PetVaccineRecord;
import com.petclinic.mapper.PetInfoMapper;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.mapper.PetVaccineRecordMapper;
import com.petclinic.service.NotificationService;
import com.petclinic.service.VaccineRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 宠物电子疫苗本与驱虫免疫服务实现 (免疫程序模板化推算与到期提醒扫描)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VaccineRecordServiceImpl extends ServiceImpl<PetVaccineRecordMapper, PetVaccineRecord> implements VaccineRecordService {

    private final NotificationService notificationService;
    private final PetInfoMapper petInfoMapper;
    private final PetOwnerMapper petOwnerMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PetVaccineRecord addVaccineRecord(PetVaccineRecord record) {
        if (record.getInoculationDate() == null) {
            record.setInoculationDate(LocalDate.now());
        }
        if (record.getVaccineDictId() == null) {
            record.setVaccineDictId(1L);
        }
        if (StrUtil.isBlank(record.getBatchNumber())) {
            record.setBatchNumber("VAC" + System.currentTimeMillis() % 1000000);
        }
        if (record.getDoctorId() == null) {
            Long docId = com.petclinic.security.SecurityUtils.getCurrentDoctorIdFromToken();
            record.setDoctorId(docId != null ? docId : 1L);
        }

        // 1. 规则8: 若未手动指定下次接种日，则依据程序模板自动推算
        if (record.getNextDueDate() == null) {
            LocalDate nextDue = calculateNextDueDate(record.getVaccineName(), record.getInoculationDate());
            record.setNextDueDate(nextDue);
        }

        // 2. 保存疫苗/驱虫记录
        save(record);

        log.info("成功登记宠物 [{}] 疫苗/驱虫记录: [{}], 本次接种: {}, 下次到期: {}",
                record.getPetId(), record.getVaccineName(), record.getInoculationDate(), record.getNextDueDate());
        return record;
    }

    @Override
    public List<PetVaccineRecord> getByPetId(Long petId) {
        return lambdaQuery()
                .eq(PetVaccineRecord::getPetId, petId)
                .orderByDesc(PetVaccineRecord::getInoculationDate)
                .list();
    }

    @Override
    public LocalDate calculateNextDueDate(String vaccineType, LocalDate inoculateDate) {
        LocalDate baseDate = inoculateDate != null ? inoculateDate : LocalDate.now();
        if (StrUtil.isBlank(vaccineType)) {
            return baseDate.plusYears(1);
        }

        String typeUpper = vaccineType.toUpperCase();
        // 幼宠多联核心疫苗 (首免基础程序: 间隔 21 天)
        if (typeUpper.contains("三联") || typeUpper.contains("四联") || typeUpper.contains("八联")
                || typeUpper.contains("首免") || typeUpper.contains("PUPPY") || typeUpper.contains("KITTEN")) {
            return baseDate.plusDays(21);
        }

        // 体外驱虫 (通常月月驱: 间隔 30 天)
        if (typeUpper.contains("外驱") || typeUpper.contains("滴剂") || typeUpper.contains("DEWORM_OUTER")) {
            return baseDate.plusDays(30);
        }

        // 体内驱虫 (通常每季度一次: 间隔 90 天)
        if (typeUpper.contains("内驱") || typeUpper.contains("DEWORM_INNER")) {
            return baseDate.plusDays(90);
        }

        // 狂犬疫苗及年度常规加强疫苗: 间隔 365 天 (1 年)
        return baseDate.plusYears(1);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int scanAndSendUpcomingReminders(int advanceDays) {
        LocalDate targetDueDate = LocalDate.now().plusDays(advanceDays);
        List<PetVaccineRecord> expiringRecords = lambdaQuery()
                .eq(PetVaccineRecord::getNextDueDate, targetDueDate)
                .list();

        int sentCount = 0;
        for (PetVaccineRecord record : expiringRecords) {
            PetInfo pet = petInfoMapper.selectById(record.getPetId());
            if (pet == null || pet.getOwnerId() == null) continue;

            PetOwner owner = petOwnerMapper.selectById(pet.getOwnerId());
            Long userId = owner != null ? owner.getUserId() : null;

            String title = "【疫苗免疫到期预警】您的爱宠 " + pet.getName() + " 即将到期！";
            String content = "您的爱宠 [" + pet.getName() + "] 接种的 [" + record.getVaccineName() +
                    "] 预计将于 " + targetDueDate + "（距今 " + advanceDays + " 天）到期，为保障爱宠免疫屏障，请提前登录平台预约出诊医生进行加强接种。";

            notificationService.sendNotification(userId, pet.getOwnerId(), title, content, StatusConstant.NotificationType.VACCINE_DUE);
            sentCount++;
        }

        log.info("疫苗到期定时任务执行完毕，目标日期 [{}], 成功发送预警通知: {} 条", targetDueDate, sentCount);
        return sentCount;
    }
}
