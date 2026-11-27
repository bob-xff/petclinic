package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.ExamOrderCreateRequest;
import com.petclinic.dto.ExamReportRequest;
import com.petclinic.entity.ClinicVisit;
import com.petclinic.entity.MedExamOrder;
import com.petclinic.mapper.ClinicVisitMapper;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.ExamOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 检验检查申请单与报告回填控制器 (规则7: 已执行不可退)
 */
@RestController
@RequestMapping("/api/v1/exams")
@RequiredArgsConstructor
public class ExamOrderController {

    private final ExamOrderService examOrderService;
    private final ClinicVisitMapper clinicVisitMapper;
    private final PetOwnerMapper petOwnerMapper;

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public Result<MedExamOrder> createExamOrder(@Valid @RequestBody ExamOrderCreateRequest request) {
        MedExamOrder examOrder = examOrderService.createExamOrder(request);
        return Result.ok("检查单开立成功", examOrder);
    }

    @RequestMapping(value = "/{id:\\d+}/execute", method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> executeExam(@PathVariable Long id, @RequestParam(required = false) Long executorId) {
        if (executorId == null) {
            executorId = SecurityUtils.getCurrentUserId();
        }
        boolean executed = examOrderService.executeExam(id, executorId);
        return Result.ok("检查已执行，开始检验分析", executed);
    }

    @RequestMapping(value = "/{id:\\d+}/report", method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> submitReport(@PathVariable Long id, @Valid @RequestBody ExamReportRequest request) {
        if (request.getExamOrderId() == null) {
            request.setExamOrderId(id);
        }
        if (request.getReporterId() == null) {
            request.setReporterId(SecurityUtils.getCurrentUserId());
        }
        boolean reported = examOrderService.submitReport(request);
        return Result.ok("检验检查报告已成功出具", reported);
    }

    @PostMapping("/upload")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<String> uploadExamReportImage() {
        return Result.ok("上传成功", "/uploads/mock-exam-report.png");
    }

    @GetMapping("/visit/{visitId:\\d+}")
    public Result<List<MedExamOrder>> getExamsByVisitId(@PathVariable Long visitId) {
        if (SecurityUtils.isOwner()) {
            ClinicVisit visit = clinicVisitMapper.selectById(visitId);
            if (visit == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "就诊单不存在");
            }
            SecurityUtils.assertOwnerOrStaff(visit.getOwnerId(), petOwnerMapper);
        }
        List<MedExamOrder> list = examOrderService.getByVisitId(visitId);
        return Result.ok(list);
    }

    @GetMapping("/{id:\\d+}")
    public Result<MedExamOrder> getExamById(@PathVariable Long id) {
        MedExamOrder order = examOrderService.getById(id);
        if (order != null && SecurityUtils.isOwner()) {
            ClinicVisit visit = clinicVisitMapper.selectById(order.getVisitId());
            SecurityUtils.assertOwnerOrStaff(visit != null ? visit.getOwnerId() : null, petOwnerMapper);
        }
        return Result.ok(order);
    }

    @GetMapping({"", "/page", "/list"})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<PageResult<MedExamOrder>> listExamOrders(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status) {
        IPage<MedExamOrder> page = examOrderService.getExamOrderPage(pageNum, pageSize, status);
        return Result.ok(PageResult.of(page));
    }
}
