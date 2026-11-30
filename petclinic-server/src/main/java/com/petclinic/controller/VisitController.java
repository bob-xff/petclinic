package com.petclinic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.ClinicVisit;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.security.datascope.DataScope;
import com.petclinic.service.VisitService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 门诊就诊单状态机流转控制器 (规则5: 一次诊次=一只宠物)
 */
@RestController
@RequestMapping("/api/v1/visits")
@RequiredArgsConstructor
public class VisitController {

    private final VisitService visitService;
    private final PetOwnerMapper petOwnerMapper;

    @GetMapping({"", "/page", "/list"})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    @DataScope(doctorScope = true)
    public Result<PageResult<ClinicVisit>> listVisits(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String visitStatus,
            @RequestParam(required = false) Long doctorId) {
        var query = visitService.lambdaQuery();
        if (visitStatus != null && !visitStatus.isBlank()) {
            query.eq(ClinicVisit::getStatus, visitStatus);
        }
        if (doctorId != null) {
            query.eq(ClinicVisit::getDoctorId, doctorId);
        }
        var page = query.orderByDesc(ClinicVisit::getCreateTime).page(new Page<>(pageNum, pageSize));
        return Result.ok(PageResult.of(page));
    }

    @GetMapping("/today-stats")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Map<String, Object>> getTodayStats() {
        Map<String, Object> stats = new HashMap<>();
        long total = visitService.count();
        long waiting = visitService.lambdaQuery().eq(ClinicVisit::getStatus, "waiting").count();
        long consulting = visitService.lambdaQuery().eq(ClinicVisit::getStatus, "consulting").count();
        long finished = visitService.lambdaQuery().eq(ClinicVisit::getStatus, "finished").count();
        stats.put("totalVisits", total);
        stats.put("waitingCount", waiting);
        stats.put("consultingCount", consulting);
        stats.put("inVisitCount", consulting);
        stats.put("finishedCount", finished);
        stats.put("completedCount", finished);
        stats.put("bookedCount", total);
        stats.put("missedCount", 0);
        return Result.ok(stats);
    }

    @RequestMapping(value = {"/{id:\\d+}/start", "/{id:\\d+}/start-consulting"}, method = {RequestMethod.POST, RequestMethod.PUT})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> startConsulting(
            @PathVariable Long id,
            @RequestParam(required = false) Long doctorId) {
        if (doctorId == null) {
            doctorId = 1L;
        }
        boolean started = visitService.startConsulting(id, doctorId);
        return Result.ok("开始接诊", started);
    }

    @RequestMapping(value = {"/{id:\\d+}/finish", "/{id:\\d+}/finish-consulting"}, method = {RequestMethod.POST, RequestMethod.PUT})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> finishConsulting(@PathVariable Long id) {
        boolean finished = visitService.finishConsulting(id);
        return Result.ok("接诊已完成，请前往缴费", finished);
    }

    @PostMapping("/{id:\\d+}/complete")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> completeVisit(@PathVariable Long id) {
        boolean completed = visitService.completeVisit(id);
        return Result.ok("就诊全流程已顺利完成", completed);
    }

    @PostMapping("/{id:\\d+}/missed")
    @PreAuthorize("hasAnyRole('NURSE', 'DOCTOR', 'ADMIN')")
    public Result<Boolean> markMissed(@PathVariable Long id) {
        boolean missed = visitService.markMissed(id);
        return Result.ok("已标记为爽约", missed);
    }

    @GetMapping("/{id:\\d+}")
    public Result<ClinicVisit> getVisitById(@PathVariable Long id) {
        ClinicVisit visit = visitService.getById(id);
        if (visit != null) {
            SecurityUtils.assertOwnerOrStaff(visit.getOwnerId(), petOwnerMapper);
        }
        return Result.ok(visit);
    }
}
