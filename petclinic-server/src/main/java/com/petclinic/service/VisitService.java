package com.petclinic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.ClinicVisit;

/**
 * 门诊就诊单生命周期状态机服务接口 (规则5: 一次诊次=一只宠物)
 */
public interface VisitService extends IService<ClinicVisit> {

    /**
     * 开始接诊 (医生叫号后点击接诊，状态由 waiting/calling 转 consulting)
     */
    boolean startConsulting(Long visitId, Long doctorId);

    /**
     * 完成接诊并开出待缴费清单 (状态转 to_pay)
     */
    boolean finishConsulting(Long visitId);

    /**
     * 账单结算完毕，流转至就诊已完成 (状态转 finished)
     */
    boolean completeVisit(Long visitId);

    /**
     * 标记爽约 (未签到爽约或过号未处理)
     */
    boolean markMissed(Long visitId);
}
