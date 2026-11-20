package com.petclinic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.PetVaccineRecord;

import java.time.LocalDate;
import java.util.List;

/**
 * 宠物电子疫苗本与驱虫免疫服务接口 (规则8: 程序模板化；按上次接种推算；提前7天提醒)
 */
public interface VaccineRecordService extends IService<PetVaccineRecord> {

    /**
     * 新增接种/驱虫记录 (自动根据模板推算下一针接种日期)
     */
    PetVaccineRecord addVaccineRecord(PetVaccineRecord record);

    /**
     * 查询指定宠物的电子疫苗与驱虫档案记录
     */
    List<PetVaccineRecord> getByPetId(Long petId);

    /**
     * 计算推算下一针到期日期 (根据物种、疫苗类型与间隔天数推算 规则8)
     */
    LocalDate calculateNextDueDate(String vaccineType, LocalDate inoculateDate);

    /**
     * 定时任务扫描：提前7天扫描到期疫苗并自动生成站内提醒
     */
    int scanAndSendUpcomingReminders(int advanceDays);
}
