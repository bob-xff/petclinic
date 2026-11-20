package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.PrescriptionCreateRequest;
import com.petclinic.entity.MedPrescItem;
import com.petclinic.entity.MedPrescription;

import java.util.List;

/**
 * 门诊处方管理服务接口 (规则6: 处方关联诊断; 规则7: 未发药可退，已发药不可退)
 */
public interface PrescriptionService extends IService<MedPrescription> {

    /**
     * 医生开立处方 (校验绑定病历诊断，并计算金额汇总)
     */
    MedPrescription createPrescription(PrescriptionCreateRequest request);

    /**
     * 处方作废 (未发药且未付款前可作废)
     */
    boolean voidPrescription(Long prescId, String voidReason);

    /**
     * 护士/药剂师调配发药 (发药后处方状态变为 dispensed，不可再退药)
     */
    boolean dispenseMedicine(Long prescId, Long dispenserId);

    /**
     * 获取指定处方的药品明细项列表
     */
    List<MedPrescItem> getPrescriptionItems(Long prescId);

    /**
     * 分页查询处方列表
     */
    IPage<MedPrescription> getPrescriptionPage(int pageNum, int pageSize, Long visitId);
}
