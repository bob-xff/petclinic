package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.ExamOrderCreateRequest;
import com.petclinic.dto.ExamReportRequest;
import com.petclinic.entity.MedExamOrder;

import java.util.List;

/**
 * 检验检查申请单服务接口 (规则7: 已执行项目不可退费)
 */
public interface ExamOrderService extends IService<MedExamOrder> {

    /**
     * 医生开具检查申请单
     */
    MedExamOrder createExamOrder(ExamOrderCreateRequest request);

    /**
     * 执行化验/采样 (状态变为 executed，不可再退费)
     */
    boolean executeExam(Long examOrderId, Long executorId);

    /**
     * 检验医师回填检验报告与图像 (状态变为 reported)
     */
    boolean submitReport(ExamReportRequest request);

    /**
     * 获取指定就诊的所有检查项目单
     */
    List<MedExamOrder> getByVisitId(Long visitId);

    /**
     * 获取当前宠主名下全部检查申请与检验报告 (支持按宠物过滤)
     */
    List<MedExamOrder> getMyExamOrders(Long ownerId, Long petId);

    /**
     * 分页查询检验检查单
     */
    IPage<MedExamOrder> getExamOrderPage(int pageNum, int pageSize, String status);
}
