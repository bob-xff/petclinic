package com.petclinic.controller;

import com.petclinic.common.Result;
import com.petclinic.entity.SysDict;
import com.petclinic.service.DictService;
import lombok.RequiredArgsConstructor;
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

    /**
     * 根据字典类型获取有效字典项列表 (科室类型/检查项目/药品分类/疫苗模板等)
     */
    @GetMapping("/type/{dictType}")
    public Result<List<SysDict>> getByDictType(@PathVariable String dictType) {
        List<SysDict> list = dictService.getByDictType(dictType);
        return Result.ok(list);
    }

    /**
     * 查询所有字典列表 (兼容 /list 和 /list-all)
     */
    @GetMapping({"", "/list", "/list-all"})
    public Result<List<SysDict>> listAllDicts() {
        List<SysDict> list = dictService.list();
        return Result.ok(list);
    }

    /**
     * 新增字典项
     */
    @PostMapping
    public Result<Boolean> createDict(@RequestBody SysDict dict) {
        boolean saved = dictService.save(dict);
        return Result.ok(saved);
    }

    /**
     * 修改字典项
     */
    @PutMapping("/{id:\\d+}")
    public Result<Boolean> updateDict(@PathVariable Long id, @RequestBody SysDict dict) {
        dict.setId(id);
        boolean updated = dictService.updateById(dict);
        return Result.ok(updated);
    }

    /**
     * 删除字典项
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Boolean> deleteDict(@PathVariable Long id) {
        boolean removed = dictService.removeById(id);
        return Result.ok(removed);
    }

    /**
     * 药品字典列表
     */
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

    /**
     * 新增药品字典
     */
    @PostMapping("/drugs")
    public Result<Boolean> createDrug(@RequestBody SysDict dict) {
        if (dict.getDictType() == null) {
            dict.setDictType("drug_catalog");
        }
        boolean saved = dictService.save(dict);
        return Result.ok(saved);
    }

    /**
     * 修改药品字典
     */
    @PutMapping("/drugs/{id:\\d+}")
    public Result<Boolean> updateDrug(@PathVariable Long id, @RequestBody SysDict dict) {
        dict.setId(id);
        boolean updated = dictService.updateById(dict);
        return Result.ok(updated);
    }

    /**
     * 删除药品字典
     */
    @DeleteMapping("/drugs/{id:\\d+}")
    public Result<Boolean> deleteDrug(@PathVariable Long id) {
        boolean removed = dictService.removeById(id);
        return Result.ok(removed);
    }
}
