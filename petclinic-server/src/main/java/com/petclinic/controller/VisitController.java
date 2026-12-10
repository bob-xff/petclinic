package com.petclinic.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.entity.*;
import com.petclinic.mapper.*;
import com.petclinic.security.SecurityUtils;
import com.petclinic.security.datascope.DataScope;
import com.petclinic.service.VisitService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 门诊就诊单状态机流转控制器 (规则5: 一次诊次=一只宠物)
 */
@RestController
@RequestMapping("/api/v1/visits")
@RequiredArgsConstructor
public class VisitController {

    private final VisitService visitService;
    private final PetOwnerMapper petOwnerMapper;
    private final ClinicAppointmentMapper clinicAppointmentMapper;
    private final FinBillMapper finBillMapper;
    private final PetInfoMapper petInfoMapper;
    private final ClinicDeptMapper clinicDeptMapper;
    private final ClinicDoctorMapper clinicDoctorMapper;
    private final SysUserMapper sysUserMapper;
    private final ClinicReviewMapper clinicReviewMapper;

    @GetMapping({"", "/page", "/list"})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    @DataScope(doctorScope = true)
    public Result<PageResult<ClinicVisit>> listVisits(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) String status) {
        if (SecurityUtils.isOwner()) {
            ownerId = SecurityUtils.resolveCurrentOwnerId(petOwnerMapper);
        }
        var query = visitService.lambdaQuery();
        if (doctorId != null) {
            query.eq(ClinicVisit::getDoctorId, doctorId);
        }
        if (ownerId != null) {
            query.eq(ClinicVisit::getOwnerId, ownerId);
        }
        if (status != null && !status.isEmpty()) {
            query.eq(ClinicVisit::getStatus, status);
        }
        var page = query.orderByDesc(ClinicVisit::getCreateTime).page(new Page<>(pageNum, pageSize));
        return Result.ok(PageResult.of(page));
    }

    @GetMapping("/today-stats")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Map<String, Object>> getTodayStats() {
        Map<String, Object> stats = new HashMap<>();
        long total = visitService.count();
        long waiting = visitService.lambdaQuery().eq(ClinicVisit::getStatus, StatusConstant.Visit.WAITING).count();
        long consulting = visitService.lambdaQuery().eq(ClinicVisit::getStatus, StatusConstant.Visit.CONSULTING).count();
        long finished = visitService.lambdaQuery().eq(ClinicVisit::getStatus, StatusConstant.Visit.FINISHED).count();
        long missed = clinicAppointmentMapper.selectCount(
                new LambdaQueryWrapper<ClinicAppointment>()
                        .eq(ClinicAppointment::getStatus, StatusConstant.Appointment.MISSED)
        );
        stats.put("totalVisits", total);
        stats.put("waitingCount", waiting);
        stats.put("consultingCount", consulting);
        stats.put("inVisitCount", consulting);
        stats.put("finishedCount", finished);
        stats.put("completedCount", finished);
        stats.put("bookedCount", clinicAppointmentMapper.selectCount(null));
        stats.put("missedCount", missed);
        return Result.ok(stats);
    }

    @GetMapping("/dashboard-stats")
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Map<String, Object>> getDashboardStats() {
        Map<String, Object> result = new LinkedHashMap<>();

        List<ClinicVisit> allVisits = visitService.list();
        long totalAppointments = clinicAppointmentMapper.selectCount(null);
        long totalVisits = allVisits.size();
        long finishedVisits = allVisits.stream().filter(v -> StatusConstant.Visit.FINISHED.equalsIgnoreCase(v.getStatus())).count();

        List<FinBill> paidBills = finBillMapper.selectList(
                new LambdaQueryWrapper<FinBill>().eq(FinBill::getPayStatus, StatusConstant.Bill.PAID)
        );
        BigDecimal totalRevenue = paidBills.stream()
                .map(b -> b.getActualAmount() != null && b.getActualAmount().compareTo(BigDecimal.ZERO) > 0
                        ? b.getActualAmount()
                        : (b.getTotalAmount() != null ? b.getTotalAmount() : BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal avgOrder = paidBills.isEmpty()
                ? BigDecimal.ZERO
                : totalRevenue.divide(BigDecimal.valueOf(paidBills.size()), 2, RoundingMode.HALF_UP);

        long totalBills = finBillMapper.selectCount(null);
        double paidRate = totalBills == 0 ? 0.0 : (paidBills.size() * 100.0 / totalBills);

        result.put("totalAppointments", totalAppointments);
        result.put("totalVisits", totalVisits);
        result.put("finishedVisits", finishedVisits);
        result.put("totalRevenue", totalRevenue.setScale(2, RoundingMode.HALF_UP));
        result.put("avgOrderAmount", avgOrder);
        result.put("paidBillRate", Math.round(paidRate * 10.0) / 10.0);

        // 物种分布统计
        List<PetInfo> pets = petInfoMapper.selectList(null);
        Map<String, Long> speciesCount = pets.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getSpecies() != null ? p.getSpecies() : "其他",
                        Collectors.counting()
                ));
        result.put("speciesBreakdown", speciesCount);

        // 科室运营效能统计
        List<ClinicDept> depts = clinicDeptMapper.selectList(new LambdaQueryWrapper<ClinicDept>().eq(ClinicDept::getStatus, 1));
        List<ClinicDoctor> doctors = clinicDoctorMapper.selectList(null);
        Set<Long> docUserIds = doctors.stream().map(ClinicDoctor::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, SysUser> docUserMap = docUserIds.isEmpty() ? Collections.emptyMap() :
                sysUserMapper.selectBatchIds(docUserIds).stream().collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        List<ClinicReview> reviews = clinicReviewMapper.selectList(null);

        List<Map<String, Object>> deptMetrics = new ArrayList<>();
        for (ClinicDept dept : depts) {
            ClinicDoctor doc = doctors.stream().filter(d -> dept.getId().equals(d.getDeptId())).findFirst().orElse(null);
            SysUser docUser = (doc != null && doc.getUserId() != null) ? docUserMap.get(doc.getUserId()) : null;
            long deptVisitCount = allVisits.stream().filter(v -> dept.getId().equals(v.getDeptId())).count();
            long passedCount = allVisits.stream()
                    .filter(v -> dept.getId().equals(v.getDeptId()) && StatusConstant.Visit.PASSED.equalsIgnoreCase(v.getStatus()))
                    .count();
            double passRate = deptVisitCount == 0 ? 0.0 : Math.round((passedCount * 1000.0 / deptVisitCount)) / 10.0;

            double avgRating = 5.0;
            if (doc != null) {
                List<Integer> docRatings = reviews.stream()
                        .filter(r -> doc.getId().equals(r.getDoctorId()) && r.getStarRating() != null)
                        .map(ClinicReview::getStarRating)
                        .toList();
                if (!docRatings.isEmpty()) {
                    avgRating = Math.round(docRatings.stream().mapToInt(Integer::intValue).average().orElse(5.0) * 10.0) / 10.0;
                }
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("deptId", dept.getId());
            m.put("roomName", dept.getDeptName());
            m.put("doctorName", docUser != null ? docUser.getRealName() : "值班医师");
            m.put("title", doc != null && doc.getTitle() != null ? doc.getTitle() : "主治兽医");
            m.put("visitCount", deptVisitCount);
            m.put("passRate", passRate);
            m.put("rating", avgRating);
            deptMetrics.add(m);
        }
        result.put("deptMetrics", deptMetrics);

        // 按日期汇总最近趋势
        Map<LocalDate, Long> visitsByDate = allVisits.stream()
                .filter(v -> v.getCreateTime() != null)
                .collect(Collectors.groupingBy(v -> v.getCreateTime().toLocalDate(), TreeMap::new, Collectors.counting()));
        List<Map<String, Object>> trend = new ArrayList<>();
        visitsByDate.forEach((date, count) -> {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", date.toString());
            point.put("visits", count);
            trend.add(point);
        });
        result.put("visitTrend", trend);

        return Result.ok(result);
    }

    @RequestMapping(value = {"/{id:\\d+}/start", "/{id:\\d+}/start-consulting"}, method = {RequestMethod.POST, RequestMethod.PUT})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> startConsulting(
            @PathVariable Long id,
            @RequestParam(required = false) Long doctorId) {
        if (doctorId == null) {
            Long tokenDocId = SecurityUtils.getCurrentDoctorIdFromToken();
            doctorId = tokenDocId != null ? tokenDocId : 1L;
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
