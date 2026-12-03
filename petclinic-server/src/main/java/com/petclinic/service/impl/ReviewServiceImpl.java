package com.petclinic.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.dto.ReviewAuditRequest;
import com.petclinic.dto.ReviewCreateRequest;
import com.petclinic.entity.ClinicReview;
import com.petclinic.mapper.ClinicReviewMapper;
import com.petclinic.security.datascope.DataScope;
import com.petclinic.service.ReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 就诊满意度评价与审核服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl extends ServiceImpl<ClinicReviewMapper, ClinicReview> implements ReviewService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClinicReview submitReview(ReviewCreateRequest request) {
        Long count = lambdaQuery().eq(ClinicReview::getVisitId, request.getVisitId()).count();
        if (count > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前诊次已提交过评价，不可重复发表！");
        }

        ClinicReview review = ClinicReview.builder()
                .visitId(request.getVisitId())
                .ownerId(request.getOwnerId())
                .doctorId(request.getDoctorId())
                .starRating(request.getStarRating())
                .content(request.getContent())
                .isAnonymous(request.getIsAnonymous() != null ? request.getIsAnonymous() : 0)
                .status(StatusConstant.Review.APPROVED) // 默认审核通过展示
                .build();
        save(review);
        log.info("就诊单 [{}] 成功提交评价，星级: {} 星", request.getVisitId(), request.getStarRating());
        return review;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean auditReview(ReviewAuditRequest request) {
        ClinicReview review = getById(request.getReviewId());
        if (review == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评价不存在");
        }
        review.setStatus(request.getStatus());
        review.setAuditReply(request.getAuditReply());
        updateById(review);
        log.info("评价 [{}] 审核结果更新为: {}", review.getId(), request.getStatus());
        return true;
    }

    @Override
    @DataScope(ignore = true)
    public IPage<ClinicReview> getPublicReviewPage(int pageNum, int pageSize, Long doctorId) {
        Page<ClinicReview> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ClinicReview> query = new LambdaQueryWrapper<>();
        query.eq(ClinicReview::getStatus, StatusConstant.Review.APPROVED);
        if (doctorId != null) {
            query.eq(ClinicReview::getDoctorId, doctorId);
        }
        query.orderByDesc(ClinicReview::getId);
        return page(page, query);
    }

    @Override
    public IPage<ClinicReview> getAdminReviewPage(int pageNum, int pageSize, String status) {
        Page<ClinicReview> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ClinicReview> query = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(status)) {
            query.eq(ClinicReview::getStatus, status);
        }
        query.orderByDesc(ClinicReview::getId);
        return page(page, query);
    }
}
