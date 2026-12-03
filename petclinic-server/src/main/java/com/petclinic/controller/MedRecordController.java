package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.MedRecordCreateRequest;
import com.petclinic.dto.MedRecordLogRequest;
import com.petclinic.entity.ClinicVisit;
import com.petclinic.entity.MedRecord;
import com.petclinic.entity.MedRecordLog;
import com.petclinic.entity.PetInfo;
import com.petclinic.mapper.ClinicVisitMapper;
import com.petclinic.mapper.PetInfoMapper;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.security.datascope.DataScope;
import com.petclinic.service.MedRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 门诊电子病历控制器 (规则6: 主诉/诊断/体重必填; 提交后不可改只能追加; 规则10: 权限隔离)
 */
@RestController
@RequestMapping("/api/v1/records")
@RequiredArgsConstructor
public class MedRecordController {

    private final MedRecordService medRecordService;
    private final PetInfoMapper petInfoMapper;
    private final PetOwnerMapper petOwnerMapper;
    private final ClinicVisitMapper clinicVisitMapper;

    @PostMapping("/draft")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public Result<MedRecord> saveDraft(@RequestBody MedRecordCreateRequest request) {
        if (request.getVisitId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "就诊ID不能为空");
        }
        MedRecord record = medRecordService.saveDraft(request);
        return Result.ok("病历草稿保存成功", record);
    }

    @PostMapping(value = {"/submit", ""})
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public Result<MedRecord> submitRecord(@Valid @RequestBody MedRecordCreateRequest request) {
        MedRecord record = medRecordService.submitRecord(request);
        return Result.ok("病历正式提交归档成功", record);
    }

    @PostMapping(value = {"/append-log", "/{recordId:\\d+}/logs"})
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public Result<MedRecordLog> appendLog(
            @PathVariable(required = false) Long recordId,
            @Valid @RequestBody MedRecordLogRequest request) {
        if (recordId != null && request.getRecordId() == null) {
            request.setRecordId(recordId);
        }
        MedRecordLog log = medRecordService.addModifyLog(request);
        return Result.ok("病历修正日志追加成功", log);
    }

    @GetMapping("/visit/{visitId:\\d+}")
    public Result<MedRecord> getRecordByVisitId(@PathVariable Long visitId) {
        if (SecurityUtils.isOwner()) {
            ClinicVisit visit = clinicVisitMapper.selectById(visitId);
            SecurityUtils.assertOwnerOrStaff(visit != null ? visit.getOwnerId() : null, petOwnerMapper);
        }
        MedRecord record = medRecordService.getRecordByVisitId(visitId);
        return Result.ok(record);
    }

    @GetMapping("/pet/{petId:\\d+}/timeline")
    public Result<List<MedRecord>> getPetTimeline(@PathVariable Long petId) {
        if (SecurityUtils.isOwner()) {
            PetInfo pet = petInfoMapper.selectById(petId);
            SecurityUtils.assertOwnerOrStaff(pet != null ? pet.getOwnerId() : null, petOwnerMapper);
        }
        List<MedRecord> timeline = medRecordService.getPetTimeline(petId);
        return Result.ok(timeline);
    }

    @GetMapping("/{id:\\d+}")
    public Result<MedRecord> getRecordById(@PathVariable Long id) {
        MedRecord record = medRecordService.getRecordDetail(id);
        if (record != null && SecurityUtils.isOwner()) {
            PetInfo pet = petInfoMapper.selectById(record.getPetId());
            SecurityUtils.assertOwnerOrStaff(pet != null ? pet.getOwnerId() : null, petOwnerMapper);
        }
        return Result.ok(record);
    }

    @GetMapping({"", "/page", "/list"})
    @DataScope(doctorScope = true)
    public Result<PageResult<MedRecord>> getRecordPage(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long ownerId) {
        Long effectiveOwnerId = ownerId;
        if (SecurityUtils.isOwner()) {
            effectiveOwnerId = SecurityUtils.resolveCurrentOwnerId(petOwnerMapper);
        }
        IPage<MedRecord> page = medRecordService.getRecordPage(pageNum, pageSize, doctorId, effectiveOwnerId);
        return Result.ok(PageResult.of(page));
    }
}
