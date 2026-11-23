package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.PetInfo;
import com.petclinic.service.PetService;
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
 * 宠物档案管理控制器
 */
@RestController
@RequestMapping("/api/v1/pets")
@RequiredArgsConstructor
public class PetController {

    private final PetService petService;

    /**
     * 分页查询宠物档案列表 (兼容 /page, /list 与直接根路径)
     */
    @GetMapping({"", "/page", "/list"})
    public Result<PageResult<PetInfo>> listPets(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword) {
        IPage<PetInfo> page = petService.getPetPage(pageNum, pageSize, keyword);
        return Result.ok(PageResult.of(page));
    }

    /**
     * 根据宠物主 ID 查询名下所有宠物 (H5 端卡片式切换)
     */
    @GetMapping("/owner/{ownerId:\\d+}")
    public Result<List<PetInfo>> getPetsByOwnerId(@PathVariable Long ownerId) {
        List<PetInfo> pets = petService.getByOwnerId(ownerId);
        return Result.ok(pets);
    }

    /**
     * 查询指定宠物详情 (限定数字正则防止截胡)
     */
    @GetMapping("/{id:\\d+}")
    public Result<PetInfo> getPetById(@PathVariable Long id) {
        PetInfo pet = petService.getById(id);
        return Result.ok(pet);
    }

    /**
     * 新建宠物档案
     */
    @PostMapping
    public Result<Boolean> createPet(@RequestBody PetInfo pet) {
        boolean saved = petService.save(pet);
        return Result.ok(saved);
    }

    /**
     * 更新宠物档案
     */
    @PutMapping(value = {"", "/{id:\\d+}"})
    public Result<Boolean> updatePet(@PathVariable(required = false) Long id, @RequestBody PetInfo pet) {
        if (id != null) {
            pet.setId(id);
        }
        boolean updated = petService.updateById(pet);
        return Result.ok(updated);
    }

    /**
     * 获取宠物体重趋势记录
     */
    @GetMapping("/{petId:\\d+}/weights")
    public Result<List<java.util.Map<String, Object>>> getPetWeights(@PathVariable Long petId) {
        PetInfo pet = petService.getById(petId);
        List<java.util.Map<String, Object>> weights = new java.util.ArrayList<>();
        if (pet != null && pet.getWeight() != null) {
            java.util.Map<String, Object> map = new java.util.HashMap<>();
            map.put("weight", pet.getWeight());
            map.put("recordDate", pet.getUpdateTime() != null ? pet.getUpdateTime().toLocalDate() : java.time.LocalDate.now());
            weights.add(map);
        }
        return Result.ok(weights);
    }

    /**
     * 逻辑删除宠物档案
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Boolean> deletePet(@PathVariable Long id) {
        boolean removed = petService.removeById(id);
        return Result.ok(removed);
    }
}
