package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.ClinicDoctor;
import com.petclinic.service.DoctorService;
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

import java.util.List;

/**
 * 门诊医生管理控制器
 */
@RestController
@RequestMapping("/api/v1/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;

    /**
     * 分页查询医生列表 (支持 /doctors, /doctors/list 与 /doctors/page)
     */
    @GetMapping({"", "/list", "/page"})
    public Result<PageResult<ClinicDoctor>> listDoctors(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String keyword) {
        if (deptId != null) {
            List<ClinicDoctor> doctors = doctorService.getByDeptId(deptId);
            com.baomidou.mybatisplus.extension.plugins.pagination.Page<ClinicDoctor> page =
                    new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize);
            page.setRecords(doctors);
            page.setTotal(doctors.size());
            return Result.ok(PageResult.of(page));
        }
        IPage<ClinicDoctor> page = doctorService.getDoctorPage(pageNum, pageSize, keyword);
        return Result.ok(PageResult.of(page));
    }

    /**
     * 按科室查询可接诊医生列表 (预约挂号第一步筛选)
     */
    @GetMapping("/dept/{deptId:\\d+}")
    public Result<List<ClinicDoctor>> getDoctorsByDeptId(@PathVariable Long deptId) {
        List<ClinicDoctor> doctors = doctorService.getByDeptId(deptId);
        return Result.ok(doctors);
    }

    /**
     * 查询医生详情 (限制为数字ID，防止截胡 /list 等子路径)
     */
    @GetMapping("/{id:\\d+}")
    public Result<ClinicDoctor> getDoctorById(@PathVariable Long id) {
        ClinicDoctor doctor = doctorService.getById(id);
        return Result.ok(doctor);
    }

    /**
     * 新增医生信息
     */
    @PostMapping
    public Result<Boolean> createDoctor(@RequestBody ClinicDoctor doctor) {
        boolean saved = doctorService.save(doctor);
        return Result.ok(saved);
    }

    /**
     * 修改医生档案
     */
    @PutMapping(value = {"/{id:\\d+}", ""})
    public Result<Boolean> updateDoctor(@PathVariable(required = false) Long id, @RequestBody ClinicDoctor doctor) {
        if (id != null) {
            doctor.setId(id);
        }
        boolean updated = doctorService.updateById(doctor);
        return Result.ok(updated);
    }

    /**
     * 删除医生档案
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Boolean> deleteDoctor(@PathVariable Long id) {
        boolean removed = doctorService.removeById(id);
        return Result.ok(removed);
    }
}
