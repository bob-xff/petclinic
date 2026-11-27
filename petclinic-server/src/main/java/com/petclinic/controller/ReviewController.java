package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.ReviewAuditRequest;
import com.petclinic.dto.ReviewCreateRequest;
import com.petclinic.entity.ClinicReview;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 就诊满意度评价与质控审核控制器
 */
@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final PetOwnerMapper petOwnerMapper;

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public Result<ClinicReview> submitReview(@Valid @RequestBody ReviewCreateRequest request) {
        if (SecurityUtils.isOwner()) {
            request.setOwnerId(SecurityUtils.resolveCurrentOwnerId(petOwnerMapper));
        }
        ClinicReview review = reviewService.submitReview(request);
        return Result.ok("评价提交成功，感谢您的反馈", review);
    }

    @RequestMapping(value = {"/audit", "/{id:\\d+}/audit"}, method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('ADMIN', 'NURSE')")
    public Result<Boolean> auditReview(
            @PathVariable(required = false) Long id,
            @Valid @RequestBody ReviewAuditRequest request) {
        if (id != null && request.getReviewId() == null) {
            request.setReviewId(id);
        }
        boolean audited = reviewService.auditReview(request);
        return Result.ok("评价审核处理完成", audited);
    }

    @RequestMapping(value = "/{id:\\d+}/reply", method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('ADMIN', 'NURSE')")
    public Result<Boolean> replyReview(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        ClinicReview review = reviewService.getById(id);
        if (review != null) {
            review.setStatus("APPROVED");
            if (body != null && body.containsKey("reply")) {
                review.setAuditReply(body.get("reply"));
            }
            reviewService.updateById(review);
        }
        return Result.ok("回复评价成功", true);
    }

    @GetMapping({"/public", "/page"})
    public Result<PageResult<ClinicReview>> getPublicReviews(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long doctorId) {
        IPage<ClinicReview> page = reviewService.getPublicReviewPage(pageNum, pageSize, doctorId);
        return Result.ok(PageResult.of(page));
    }

    @GetMapping(value = {"", "/admin", "/list"})
    @PreAuthorize("hasAnyRole('ADMIN', 'NURSE')")
    public Result<PageResult<ClinicReview>> getAdminReviews(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status) {
        IPage<ClinicReview> page = reviewService.getAdminReviewPage(pageNum, pageSize, status);
        return Result.ok(PageResult.of(page));
    }

    @GetMapping("/{id:\\d+}")
    public Result<ClinicReview> getReviewById(@PathVariable Long id) {
        ClinicReview review = reviewService.getById(id);
        return Result.ok(review);
    }
}
