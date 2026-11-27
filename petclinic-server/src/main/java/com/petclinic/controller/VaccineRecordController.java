package com.petclinic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.PetInfo;
import com.petclinic.entity.PetVaccineRecord;
import com.petclinic.mapper.PetInfoMapper;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.VaccineRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 宠物电子疫苗本与免疫记录控制器 (规则8: 程序模板化；按上次接种推算；提前7天提醒)
 */
@RestController
@RequestMapping("/api/v1/vaccines")
@RequiredArgsConstructor
public class VaccineRecordController {

    private final VaccineRecordService vaccineRecordService;
    private final PetInfoMapper petInfoMapper;
    private final PetOwnerMapper petOwnerMapper;

    @PostMapping(value = {"", "/records"})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<PetVaccineRecord> addVaccineRecord(@Valid @RequestBody PetVaccineRecord record) {
        PetVaccineRecord saved = vaccineRecordService.addVaccineRecord(record);
        return Result.ok("免疫接种记录录入成功", saved);
    }

    @GetMapping(value = {"", "/records", "/page", "/list"})
    public Result<PageResult<PetVaccineRecord>> listVaccineRecords(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long petId) {
        if (SecurityUtils.isOwner()) {
            Long ownerId = SecurityUtils.resolveCurrentOwnerId(petOwnerMapper);
            if (petId != null) {
                PetInfo pet = petInfoMapper.selectById(petId);
                SecurityUtils.assertOwnerOrStaff(pet != null ? pet.getOwnerId() : null, petOwnerMapper);
            } else {
                List<PetInfo> myPets = petInfoMapper.selectList(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PetInfo>()
                                .eq(PetInfo::getOwnerId, ownerId)
                );
                if (myPets.isEmpty()) {
                    return Result.ok(PageResult.of(new Page<>(pageNum, pageSize)));
                }
                List<Long> petIds = myPets.stream().map(PetInfo::getId).toList();
                var page = vaccineRecordService.lambdaQuery()
                        .in(PetVaccineRecord::getPetId, petIds)
                        .orderByDesc(PetVaccineRecord::getInoculateDate)
                        .page(new Page<>(pageNum, pageSize));
                return Result.ok(PageResult.of(page));
            }
        }
        var query = vaccineRecordService.lambdaQuery();
        if (petId != null) {
            query.eq(PetVaccineRecord::getPetId, petId);
        }
        var page = query.orderByDesc(PetVaccineRecord::getInoculateDate).page(new Page<>(pageNum, pageSize));
        return Result.ok(PageResult.of(page));
    }

    @GetMapping("/templates")
    public Result<List<Map<String, Object>>> getVaccineTemplates() {
        return Result.ok(Collections.emptyList());
    }

    @PostMapping("/calculate-next")
    public Result<LocalDate> calculateNextDueDate(@RequestBody Map<String, Object> params) {
        String vaccineType = (String) params.get("vaccineType");
        String dateStr = (String) params.get("inoculateDate");
        LocalDate date = dateStr != null ? LocalDate.parse(dateStr) : LocalDate.now();
        LocalDate nextDate = vaccineRecordService.calculateNextDueDate(vaccineType, date);
        return Result.ok(nextDate);
    }

    @GetMapping("/reminders")
    public Result<List<PetVaccineRecord>> getVaccineReminders(
            @RequestParam(defaultValue = "7") int advanceDays) {
        LocalDate now = LocalDate.now();
        LocalDate target = now.plusDays(advanceDays);
        var query = vaccineRecordService.lambdaQuery()
                .isNotNull(PetVaccineRecord::getNextDueDate)
                .ge(PetVaccineRecord::getNextDueDate, now)
                .le(PetVaccineRecord::getNextDueDate, target);
        if (SecurityUtils.isOwner()) {
            Long ownerId = SecurityUtils.resolveCurrentOwnerId(petOwnerMapper);
            List<Long> petIds = petInfoMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PetInfo>()
                            .eq(PetInfo::getOwnerId, ownerId)
            ).stream().map(PetInfo::getId).toList();
            if (petIds.isEmpty()) {
                return Result.ok(Collections.emptyList());
            }
            query.in(PetVaccineRecord::getPetId, petIds);
        }
        return Result.ok(query.list());
    }

    @GetMapping("/pet/{petId:\\d+}")
    public Result<List<PetVaccineRecord>> getVaccineRecordsByPetId(@PathVariable Long petId) {
        if (SecurityUtils.isOwner()) {
            PetInfo pet = petInfoMapper.selectById(petId);
            SecurityUtils.assertOwnerOrStaff(pet != null ? pet.getOwnerId() : null, petOwnerMapper);
        }
        List<PetVaccineRecord> records = vaccineRecordService.getByPetId(petId);
        return Result.ok(records);
    }

    @GetMapping("/{id:\\d+}")
    public Result<PetVaccineRecord> getVaccineRecordById(@PathVariable Long id) {
        PetVaccineRecord record = vaccineRecordService.getById(id);
        if (record != null && SecurityUtils.isOwner()) {
            PetInfo pet = petInfoMapper.selectById(record.getPetId());
            SecurityUtils.assertOwnerOrStaff(pet != null ? pet.getOwnerId() : null, petOwnerMapper);
        }
        return Result.ok(record);
    }

    @PutMapping("/{id:\\d+}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> updateVaccineRecord(@PathVariable Long id, @Valid @RequestBody PetVaccineRecord record) {
        record.setId(id);
        boolean updated = vaccineRecordService.updateById(record);
        return Result.ok(updated);
    }

    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public Result<Boolean> deleteVaccineRecord(@PathVariable Long id) {
        boolean removed = vaccineRecordService.removeById(id);
        return Result.ok(removed);
    }

    @PostMapping("/scan-reminders")
    @PreAuthorize("hasAnyRole('NURSE', 'DOCTOR', 'ADMIN')")
    public Result<Integer> triggerRemindScan(@RequestParam(defaultValue = "7") int advanceDays) {
        int count = vaccineRecordService.scanAndSendUpcomingReminders(advanceDays);
        return Result.ok("疫苗到期提醒扫描完成，推送条数: " + count, count);
    }
}
