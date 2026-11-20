package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.ReviewAuditRequest;
import com.petclinic.dto.ReviewCreateRequest;
import com.petclinic.entity.ClinicReview;

/**
 * 就诊满意度评价与审核服务接口
 */
public interface ReviewService extends IService<ClinicReview> {

    /**
     * 宠物主提交评价
     */
    ClinicReview submitReview(ReviewCreateRequest request);

    /**
     * 管理端审核评价与医护回复
     */
    boolean auditReview(ReviewAuditRequest request);

    /**
     * 分页查询审核通过的公开评价列表 (支持匿名脱敏)
     */
    IPage<ClinicReview> getPublicReviewPage(int pageNum, int pageSize, Long doctorId);

    /**
     * 管理端全量分页查询评价
     */
    IPage<ClinicReview> getAdminReviewPage(int pageNum, int pageSize, String status);
}
