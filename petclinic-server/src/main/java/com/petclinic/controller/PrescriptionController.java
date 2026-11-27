package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.MedPrescItem;
import com.petclinic.entity.MedPrescription;
import com.petclinic.dto.PrescriptionCreateRequest;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.PrescriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 门诊处方管理控制器 (规则6: 处方关联诊断; 规则7: 未发药可退，已发药不可退)
 */
@RestController
@RequestMapping("/api/v1/prescriptions")
@RequiredArgsConstructor
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final PetOwnerMapper petOwnerMapper;

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public Result<MedPrescription> createPrescription(@Valid @RequestBody PrescriptionCreateRequest request) {
        MedPrescription prescription = prescriptionService.createPrescription(request);
        return Result.ok("处方开立成功", prescription);
    }

    @PostMapping("/draft")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public Result<MedPrescription> saveDraftPrescription(@Valid @RequestBody PrescriptionCreateRequest request) {
        MedPrescription prescription = prescriptionService.createPrescription(request);
        return Result.ok("处方草稿暂存成功", prescription);
    }

    @GetMapping("/visit/{visitId:\\d+}")
    public Result<List<MedPrescription>> getPrescriptionsByVisitId(@PathVariable Long visitId) {
        List<MedPrescription> list = prescriptionService.lambdaQuery().eq(MedPrescription::getVisitId, visitId).list();
        if (SecurityUtils.isOwner() && list != null && !list.isEmpty()) {
            SecurityUtils.assertOwnerOrStaff(list.get(0).getOwnerId(), petOwnerMapper);
        }
        return Result.ok(list);
    }

    @PutMapping("/{id:\\d+}/dispense")
    @PreAuthorize("hasAnyRole('NURSE', 'DOCTOR', 'ADMIN')")
    public Result<Boolean> dispenseMedicine(@PathVariable Long id, @RequestParam(required = false) Long dispenserId) {
        if (dispenserId == null) {
            dispenserId = SecurityUtils.getCurrentUserId() != null ? SecurityUtils.getCurrentUserId() : 1L;
        }
        boolean dispensed = prescriptionService.dispenseMedicine(id, dispenserId);
        return Result.ok("发药出库确认成功", dispensed);
    }

    @PutMapping("/{id:\\d+}/void")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public Result<Boolean> voidPrescription(
            @PathVariable Long id,
            @RequestParam(defaultValue = "医生调整用药") String voidReason) {
        boolean voided = prescriptionService.voidPrescription(id, voidReason);
        return Result.ok("处方已成功作废", voided);
    }

    @GetMapping("/{id:\\d+}/items")
    public Result<List<MedPrescItem>> getPrescriptionItems(@PathVariable Long id) {
        MedPrescription prescription = prescriptionService.getById(id);
        if (prescription != null) {
            SecurityUtils.assertOwnerOrStaff(prescription.getOwnerId(), petOwnerMapper);
        }
        List<MedPrescItem> items = prescriptionService.getPrescriptionItems(id);
        return Result.ok(items);
    }

    @GetMapping("/{id:\\d+}")
    public Result<MedPrescription> getPrescriptionById(@PathVariable Long id) {
        MedPrescription prescription = prescriptionService.getById(id);
        if (prescription != null) {
            SecurityUtils.assertOwnerOrStaff(prescription.getOwnerId(), petOwnerMapper);
        }
        return Result.ok(prescription);
    }

    @GetMapping({"", "/page", "/list"})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<PageResult<MedPrescription>> listPrescriptions(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long visitId) {
        IPage<MedPrescription> page = prescriptionService.getPrescriptionPage(pageNum, pageSize, visitId);
        return Result.ok(PageResult.of(page));
    }
}
