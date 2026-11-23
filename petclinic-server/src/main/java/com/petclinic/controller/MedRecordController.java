package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.MedRecordCreateRequest;
import com.petclinic.dto.MedRecordLogRequest;
import com.petclinic.entity.MedRecord;
import com.petclinic.entity.MedRecordLog;
import com.petclinic.service.MedRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

    /**
     * 暂存病历草稿
     */
    @PostMapping("/draft")
    public Result<MedRecord> saveDraft(@RequestBody MedRecordCreateRequest request) {
        MedRecord record = medRecordService.saveDraft(request);
        return Result.ok("病历草稿保存成功", record);
    }

    /**
     * 正式提交病历 (规则6: 主诉、诊断、体重必填，提交后锁定不可直接修改)
     */
    @PostMapping(value = {"/submit", ""})
    public Result<MedRecord> submitRecord(@Valid @RequestBody MedRecordCreateRequest request) {
        MedRecord record = medRecordService.submitRecord(request);
        return Result.ok("病历正式提交归档成功", record);
    }

    /**
     * 病历质控追加修改记录 (规则6: 提交后只能追加修正日志)
     */
    @PostMapping(value = {"/append-log", "/{recordId:\\d+}/logs"})
    public Result<MedRecordLog> appendLog(
            @PathVariable(required = false) Long recordId,
            @Valid @RequestBody MedRecordLogRequest request) {
        if (recordId != null && request.getRecordId() == null) {
            request.setRecordId(recordId);
        }
        MedRecordLog log = medRecordService.addModifyLog(request);
        return Result.ok("病历修正日志追加成功", log);
    }

    /**
     * 根据就诊ID查询病历
     */
    @GetMapping("/visit/{visitId:\\d+}")
    public Result<MedRecord> getRecordByVisitId(@PathVariable Long visitId) {
        MedRecord record = medRecordService.getRecordByVisitId(visitId);
        return Result.ok(record);
    }

    /**
     * 查询宠物历史病历时间轴 (H5成长档案 / 医护侧边栏时间线)
     */
    @GetMapping("/pet/{petId:\\d+}/timeline")
    public Result<List<MedRecord>> getPetTimeline(@PathVariable Long petId) {
        List<MedRecord> timeline = medRecordService.getPetTimeline(petId);
        return Result.ok(timeline);
    }

    /**
     * 查询病历详情 (限定数字正则防止截胡)
     */
    @GetMapping("/{id:\\d+}")
    public Result<MedRecord> getRecordById(@PathVariable Long id) {
        MedRecord record = medRecordService.getRecordDetail(id);
        return Result.ok(record);
    }

    /**
     * 分页查询病历记录 (兼容 /page, /list 与直接路径)
     */
    @GetMapping({"", "/page", "/list"})
    public Result<PageResult<MedRecord>> getRecordPage(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long ownerId) {
        IPage<MedRecord> page = medRecordService.getRecordPage(pageNum, pageSize, doctorId, ownerId);
        return Result.ok(PageResult.of(page));
    }
}
