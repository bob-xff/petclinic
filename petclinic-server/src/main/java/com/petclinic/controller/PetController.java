package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.PetInfo;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.PetService;
import jakarta.validation.Valid;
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
    private final PetOwnerMapper petOwnerMapper;

    @GetMapping({"", "/page", "/list"})
    public Result<PageResult<PetInfo>> listPets(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword) {
        if (SecurityUtils.isOwner()) {
            Long ownerId = SecurityUtils.resolveCurrentOwnerId(petOwnerMapper);
            IPage<PetInfo> page = petService.getOwnerPetPage(ownerId, pageNum, pageSize, keyword);
            return Result.ok(PageResult.of(page));
        }
        IPage<PetInfo> page = petService.getPetPage(pageNum, pageSize, keyword);
        return Result.ok(PageResult.of(page));
    }

    @GetMapping("/owner/{ownerId:\\d+}")
    public Result<List<PetInfo>> getPetsByOwnerId(@PathVariable Long ownerId) {
        SecurityUtils.assertOwnerOrStaff(ownerId, petOwnerMapper);
        List<PetInfo> pets = petService.getByOwnerId(ownerId);
        return Result.ok(pets);
    }

    @GetMapping("/{id:\\d+}")
    public Result<PetInfo> getPetById(@PathVariable Long id) {
        PetInfo pet = petService.getById(id);
        if (pet != null) {
            SecurityUtils.assertOwnerOrStaff(pet.getOwnerId(), petOwnerMapper);
        }
        return Result.ok(pet);
    }

    @PostMapping
    public Result<Boolean> createPet(@Valid @RequestBody PetInfo pet) {
        if (SecurityUtils.isOwner()) {
            pet.setOwnerId(SecurityUtils.resolveCurrentOwnerId(petOwnerMapper));
        }
        boolean saved = petService.save(pet);
        return Result.ok(saved);
    }

    @PutMapping(value = {"", "/{id:\\d+}"})
    public Result<Boolean> updatePet(@PathVariable(required = false) Long id, @Valid @RequestBody PetInfo pet) {
        if (id != null) {
            pet.setId(id);
        }
        if (pet.getId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "宠物ID不能为空");
        }
        PetInfo existing = petService.getById(pet.getId());
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "宠物档案不存在");
        }
        SecurityUtils.assertOwnerOrStaff(existing.getOwnerId(), petOwnerMapper);
        if (SecurityUtils.isOwner()) {
            pet.setOwnerId(existing.getOwnerId());
        }
        boolean updated = petService.updateById(pet);
        return Result.ok(updated);
    }

    @GetMapping("/{petId:\\d+}/weights")
    public Result<List<java.util.Map<String, Object>>> getPetWeights(@PathVariable Long petId) {
        PetInfo pet = petService.getById(petId);
        if (pet != null) {
            SecurityUtils.assertOwnerOrStaff(pet.getOwnerId(), petOwnerMapper);
        }
        List<java.util.Map<String, Object>> weights = new java.util.ArrayList<>();
        if (pet != null && pet.getWeight() != null) {
            java.util.Map<String, Object> map = new java.util.HashMap<>();
            map.put("weight", pet.getWeight());
            map.put("recordDate", pet.getUpdateTime() != null ? pet.getUpdateTime().toLocalDate() : java.time.LocalDate.now());
            weights.add(map);
        }
        return Result.ok(weights);
    }

    @DeleteMapping("/{id:\\d+}")
    public Result<Boolean> deletePet(@PathVariable Long id) {
        PetInfo existing = petService.getById(id);
        if (existing != null) {
            SecurityUtils.assertOwnerOrStaff(existing.getOwnerId(), petOwnerMapper);
        }
        boolean removed = petService.removeById(id);
        return Result.ok(removed);
    }
}
