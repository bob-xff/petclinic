package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.ReviewAuditRequest;
import com.petclinic.dto.ReviewCreateRequest;
import com.petclinic.entity.ClinicReview;
import com.petclinic.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

    /**
     * 宠物主提交服务评价
     */
    @PostMapping
    public Result<ClinicReview> submitReview(@Valid @RequestBody ReviewCreateRequest request) {
        ClinicReview review = reviewService.submitReview(request);
        return Result.ok("评价提交成功，感谢您的反馈", review);
    }

    /**
     * 管理端审核评价 (通过/驳回隐藏，并可回复)
     */
    @PutMapping(value = {"/audit", "/{id:\\d+}/audit"})
    public Result<Boolean> auditReview(
            @PathVariable(required = false) Long id,
            @RequestBody ReviewAuditRequest request) {
        if (id != null && request.getReviewId() == null) {
            request.setReviewId(id);
        }
        boolean audited = reviewService.auditReview(request);
        return Result.ok("评价审核处理完成", audited);
    }

    /**
     * 评价回复
     */
    @PutMapping("/{id:\\d+}/reply")
    public Result<Boolean> replyReview(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        ClinicReview review = reviewService.getById(id);
        if (review != null) {
            review.setStatus("APPROVED");
            reviewService.updateById(review);
        }
        return Result.ok("回复评价成功", true);
    }

    /**
     * 查询公开评价列表 (展示已审核通过的内容，匿名信息脱敏)
     */
    @GetMapping({"/public", "/page"})
    public Result<PageResult<ClinicReview>> getPublicReviews(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long doctorId) {
        IPage<ClinicReview> page = reviewService.getPublicReviewPage(pageNum, pageSize, doctorId);
        return Result.ok(PageResult.of(page));
    }

    /**
     * 管理端全量查询评价列表 (兼容 /page, /list, /admin 与直接路径)
     */
    @GetMapping(value = {"", "/admin", "/list"})
    public Result<PageResult<ClinicReview>> getAdminReviews(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status) {
        IPage<ClinicReview> page = reviewService.getAdminReviewPage(pageNum, pageSize, status);
        return Result.ok(PageResult.of(page));
    }

    /**
     * 查询单条评价详情 (限定数字正则防止截胡)
     */
    @GetMapping("/{id:\\d+}")
    public Result<ClinicReview> getReviewById(@PathVariable Long id) {
        ClinicReview review = reviewService.getById(id);
        return Result.ok(review);
    }
}
