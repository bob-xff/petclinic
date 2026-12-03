package com.petclinic.controller;

import com.petclinic.common.Result;
import com.petclinic.entity.SysDict;
import com.petclinic.service.DictService;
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
 * 数据字典管理控制器
 */
@RestController
@RequestMapping("/api/v1/dicts")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @GetMapping("/type/{dictType}")
    public Result<List<SysDict>> getByDictType(@PathVariable String dictType) {
        List<SysDict> list = dictService.getByDictType(dictType);
        return Result.ok(list);
    }

    @GetMapping({"", "/list", "/list-all"})
    public Result<List<SysDict>> listAllDicts() {
        List<SysDict> list = dictService.list();
        return Result.ok(list);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> createDict(@Valid @RequestBody SysDict dict) {
        boolean saved = dictService.save(dict);
        return Result.ok(saved);
    }

    @PutMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> updateDict(@PathVariable Long id, @Valid @RequestBody SysDict dict) {
        dict.setId(id);
        boolean updated = dictService.updateById(dict);
        return Result.ok(updated);
    }

    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> deleteDict(@PathVariable Long id) {
        boolean removed = dictService.removeById(id);
        return Result.ok(removed);
    }

    @GetMapping("/drugs")
    public Result<List<SysDict>> listDrugs() {
        List<SysDict> list = dictService.lambdaQuery()
                .eq(SysDict::getDictType, "drug_catalog")
                .or()
                .eq(SysDict::getDictType, "drug")
                .or()
                .eq(SysDict::getDictType, "medicine")
                .list();
        return Result.ok(list);
    }

    @PostMapping("/drugs")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> createDrug(@Valid @RequestBody SysDict dict) {
        if (dict.getDictType() == null) {
            dict.setDictType("drug_catalog");
        }
        boolean saved = dictService.save(dict);
        return Result.ok(saved);
    }

    @PutMapping("/drugs/{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> updateDrug(@PathVariable Long id, @Valid @RequestBody SysDict dict) {
        dict.setId(id);
        boolean updated = dictService.updateById(dict);
        return Result.ok(updated);
    }

    @DeleteMapping("/drugs/{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> deleteDrug(@PathVariable Long id) {
        boolean removed = dictService.removeById(id);
        return Result.ok(removed);
    }
}
