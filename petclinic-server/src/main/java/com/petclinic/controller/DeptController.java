package com.petclinic.controller;

import com.petclinic.common.Result;
import com.petclinic.entity.ClinicDept;
import com.petclinic.service.DeptService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 门诊科室与诊室管理控制器
 */
@RestController
@RequestMapping({"/api/v1/depts", "/api/v1/departments"})
@RequiredArgsConstructor
public class DeptController {

    private final DeptService deptService;

    @GetMapping({"", "/list"})
    public Result<List<ClinicDept>> listDepts() {
        List<ClinicDept> depts = deptService.getActiveDepts();
        return Result.ok(depts);
    }

    @GetMapping("/{id:\\d+}")
    public Result<ClinicDept> getDeptById(@PathVariable Long id) {
        ClinicDept dept = deptService.getById(id);
        return Result.ok(dept);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> createDept(@Valid @RequestBody ClinicDept dept) {
        boolean saved = deptService.save(dept);
        return Result.ok(saved);
    }

    @PutMapping(value = {"/{id:\\d+}", ""})
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> updateDept(@PathVariable(required = false) Long id, @Valid @RequestBody ClinicDept dept) {
        if (id != null) {
            dept.setId(id);
        }
        boolean updated = deptService.updateById(dept);
        return Result.ok(updated);
    }

    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> deleteDept(@PathVariable Long id) {
        boolean removed = deptService.removeById(id);
        return Result.ok(removed);
    }
}
