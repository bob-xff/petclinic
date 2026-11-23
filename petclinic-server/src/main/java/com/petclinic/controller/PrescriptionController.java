package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.PrescriptionCreateRequest;
import com.petclinic.entity.MedPrescItem;
import com.petclinic.entity.MedPrescription;
import com.petclinic.service.PrescriptionService;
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

import java.util.List;

/**
 * 门诊处方管理控制器 (规则6: 处方关联诊断; 规则7: 未发药可退，已发药不可退)
 */
@RestController
@RequestMapping("/api/v1/prescriptions")
@RequiredArgsConstructor
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    /**
     * 兽医开具处方 (自动绑定病历诊断并计算总费用)
     */
    @PostMapping
    public Result<MedPrescription> createPrescription(@Valid @RequestBody PrescriptionCreateRequest request) {
        MedPrescription prescription = prescriptionService.createPrescription(request);
        return Result.ok("处方开立成功", prescription);
    }

    /**
     * 暂存处方草稿
     */
    @PostMapping("/draft")
    public Result<MedPrescription> saveDraftPrescription(@RequestBody PrescriptionCreateRequest request) {
        MedPrescription prescription = prescriptionService.createPrescription(request);
        return Result.ok("处方草稿暂存成功", prescription);
    }

    /**
     * 根据就诊ID查询处方列表
     */
    @GetMapping("/visit/{visitId:\\d+}")
    public Result<List<MedPrescription>> getPrescriptionsByVisitId(@PathVariable Long visitId) {
        List<MedPrescription> list = prescriptionService.lambdaQuery().eq(MedPrescription::getVisitId, visitId).list();
        return Result.ok(list);
    }

    /**
     * 护士/药房调配发药 (规则7: 发药后不可作废或退费)
     */
    @PutMapping("/{id:\\d+}/dispense")
    public Result<Boolean> dispenseMedicine(@PathVariable Long id, @RequestParam(required = false) Long dispenserId) {
        if (dispenserId == null) {
            dispenserId = 1L;
        }
        boolean dispensed = prescriptionService.dispenseMedicine(id, dispenserId);
        return Result.ok("发药出库确认成功", dispensed);
    }

    /**
     * 处方作废 (未发药且未付款前可操作)
     */
    @PutMapping("/{id:\\d+}/void")
    public Result<Boolean> voidPrescription(
            @PathVariable Long id,
            @RequestParam(defaultValue = "医生调整用药") String voidReason) {
        boolean voided = prescriptionService.voidPrescription(id, voidReason);
        return Result.ok("处方已成功作废", voided);
    }

    /**
     * 查询指定处方的药品明细列表
     */
    @GetMapping("/{id:\\d+}/items")
    public Result<List<MedPrescItem>> getPrescriptionItems(@PathVariable Long id) {
        List<MedPrescItem> items = prescriptionService.getPrescriptionItems(id);
        return Result.ok(items);
    }

    /**
     * 查询处方详情 (限定数字正则防止截胡)
     */
    @GetMapping("/{id:\\d+}")
    public Result<MedPrescription> getPrescriptionById(@PathVariable Long id) {
        MedPrescription prescription = prescriptionService.getById(id);
        return Result.ok(prescription);
    }

    /**
     * 分页查询处方列表 (兼容 /page, /list 与直接路径)
     */
    @GetMapping({"", "/page", "/list"})
    public Result<PageResult<MedPrescription>> listPrescriptions(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long visitId) {
        IPage<MedPrescription> page = prescriptionService.getPrescriptionPage(pageNum, pageSize, visitId);
        return Result.ok(PageResult.of(page));
    }
}
