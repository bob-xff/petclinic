package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.MedRecordCreateRequest;
import com.petclinic.dto.MedRecordLogRequest;
import com.petclinic.entity.MedRecord;
import com.petclinic.entity.MedRecordLog;

import java.util.List;

/**
 * 电子病历服务接口 (规则6: 主诉/诊断/体重必填; 提交后不可改只能追加; 规则9: 复诊提醒)
 */
public interface MedRecordService extends IService<MedRecord> {

    /**
     * 创建或暂存病历草稿
     */
    MedRecord saveDraft(MedRecordCreateRequest request);

    /**
     * 正式提交归档病历 (校验主诉/诊断/体重必填，提交后不可修改)
     */
    MedRecord submitRecord(MedRecordCreateRequest request);

    /**
     * 病历质控追加修正记录 (规则6: 提交后只能追加)
     */
    MedRecordLog addModifyLog(MedRecordLogRequest request);

    /**
     * 获取病历详情 (包含质控修改审计日志)
     */
    MedRecord getRecordDetail(Long recordId);

    /**
     * 根据就诊ID获取病历
     */
    MedRecord getRecordByVisitId(Long visitId);

    /**
     * 获取指定宠物的历史病历时间线
     */
    List<MedRecord> getPetTimeline(Long petId);

    /**
     * 分页查询病历 (按规则10进行角色行级权限隔离)
     */
    IPage<MedRecord> getRecordPage(int pageNum, int pageSize, Long doctorId, Long ownerId);
}
