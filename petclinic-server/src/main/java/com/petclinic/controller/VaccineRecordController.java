package com.petclinic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.PetVaccineRecord;
import com.petclinic.service.VaccineRecordService;
import lombok.RequiredArgsConstructor;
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

    /**
     * 新增接种或驱虫记录 (自动根据程序模板推算下针日期)
     */
    @PostMapping(value = {"", "/records"})
    public Result<PetVaccineRecord> addVaccineRecord(@RequestBody PetVaccineRecord record) {
        PetVaccineRecord saved = vaccineRecordService.addVaccineRecord(record);
        return Result.ok("免疫接种记录录入成功", saved);
    }

    /**
     * 分页/列表查询疫苗接种记录 (兼容 /page, /list, /records)
     */
    @GetMapping(value = {"", "/records", "/page", "/list"})
    public Result<PageResult<PetVaccineRecord>> listVaccineRecords(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long petId) {
        var query = vaccineRecordService.lambdaQuery();
        if (petId != null) {
            query.eq(PetVaccineRecord::getPetId, petId);
        }
        var page = query.orderByDesc(PetVaccineRecord::getInoculateDate).page(new Page<>(pageNum, pageSize));
        return Result.ok(PageResult.of(page));
    }

    /**
     * 获取系统内置疫苗程序模板
     */
    @GetMapping("/templates")
    public Result<List<Map<String, Object>>> getVaccineTemplates() {
        return Result.ok(Collections.emptyList());
    }

    /**
     * 根据上次接种推算下一针日期 (规则8)
     */
    @PostMapping("/calculate-next")
    public Result<LocalDate> calculateNextDueDate(@RequestBody Map<String, Object> params) {
        String vaccineType = (String) params.get("vaccineType");
        String dateStr = (String) params.get("inoculateDate");
        LocalDate date = dateStr != null ? LocalDate.parse(dateStr) : LocalDate.now();
        LocalDate nextDate = vaccineRecordService.calculateNextDueDate(vaccineType, date);
        return Result.ok(nextDate);
    }

    /**
     * 获取未来7天内即将到期的疫苗提醒预警列表 (规则8)
     */
    @GetMapping("/reminders")
    public Result<List<PetVaccineRecord>> getVaccineReminders(
            @RequestParam(defaultValue = "7") int advanceDays) {
        LocalDate now = LocalDate.now();
        LocalDate target = now.plusDays(advanceDays);
        List<PetVaccineRecord> upcoming = vaccineRecordService.lambdaQuery()
                .isNotNull(PetVaccineRecord::getNextDueDate)
                .ge(PetVaccineRecord::getNextDueDate, now)
                .le(PetVaccineRecord::getNextDueDate, target)
                .list();
        return Result.ok(upcoming);
    }

    /**
     * 根据宠物 ID 获取其电子疫苗本流水 (H5 移动端查看)
     */
    @GetMapping("/pet/{petId:\\d+}")
    public Result<List<PetVaccineRecord>> getVaccineRecordsByPetId(@PathVariable Long petId) {
        List<PetVaccineRecord> records = vaccineRecordService.getByPetId(petId);
        return Result.ok(records);
    }

    /**
     * 查询疫苗记录详情 (限定正则防截胡)
     */
    @GetMapping("/{id:\\d+}")
    public Result<PetVaccineRecord> getVaccineRecordById(@PathVariable Long id) {
        PetVaccineRecord record = vaccineRecordService.getById(id);
        return Result.ok(record);
    }

    /**
     * 修改免疫记录
     */
    @PutMapping("/{id:\\d+}")
    public Result<Boolean> updateVaccineRecord(@PathVariable Long id, @RequestBody PetVaccineRecord record) {
        record.setId(id);
        boolean updated = vaccineRecordService.updateById(record);
        return Result.ok(updated);
    }

    /**
     * 删除免疫记录
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Boolean> deleteVaccineRecord(@PathVariable Long id) {
        boolean removed = vaccineRecordService.removeById(id);
        return Result.ok(removed);
    }

    /**
     * 手动触发扫描提前到期的疫苗并发送站内提醒 (规则8: 提前 7 天)
     */
    @PostMapping("/scan-reminders")
    public Result<Integer> triggerRemindScan(@RequestParam(defaultValue = "7") int advanceDays) {
        int count = vaccineRecordService.scanAndSendUpcomingReminders(advanceDays);
        return Result.ok("疫苗到期提醒扫描完成，推送条数: " + count, count);
    }
}
