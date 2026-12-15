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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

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

    private static final Set<String> ALLOWED_EXTS = Set.of("png", "jpg", "jpeg", "webp", "pdf");

    @PostMapping("/upload")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<String> uploadExamReportImage(@RequestParam(value = "file", required = false) MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请上传有效的检验报告文件 (png/jpg/webp/pdf)");
        }
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "report.png";
        int dotIdx = original.lastIndexOf('.');
        String ext = dotIdx >= 0 ? original.substring(dotIdx + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTS.contains(ext)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的文件格式，仅允许 png/jpg/jpeg/webp/pdf");
        }
        try {
            Path dir = Paths.get("uploads", "exam-reports").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            file.transferTo(dir.resolve(filename));
            return Result.ok("上传成功", "/uploads/exam-reports/" + filename);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_SERVER_ERROR, "检验报告文件保存失败: " + e.getMessage());
        }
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

    @GetMapping("/my")
    public Result<List<MedExamOrder>> listMyExamOrders(@RequestParam(required = false) Long petId) {
        if (SecurityUtils.isOwner()) {
            Long ownerId = SecurityUtils.resolveCurrentOwnerId(petOwnerMapper);
            return Result.ok(examOrderService.getMyExamOrders(ownerId, petId));
        }
        return Result.ok(examOrderService.getExamOrderPage(1, 50, null).getRecords());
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
