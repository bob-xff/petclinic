package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.PetInfo;
import com.petclinic.entity.PetOwner;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.OwnerService;
import com.petclinic.service.PetService;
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
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 宠物主客户管理控制器
 */
@RestController
@RequestMapping("/api/v1/owners")
@RequiredArgsConstructor
public class OwnerController {

    private final OwnerService ownerService;
    private final PetService petService;
    private final PetOwnerMapper petOwnerMapper;

    @GetMapping({"", "/page", "/list"})
    @PreAuthorize("hasAnyRole('NURSE', 'DOCTOR', 'ADMIN')")
    public Result<PageResult<PetOwner>> listOwners(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword) {
        IPage<PetOwner> page = ownerService.getOwnerPage(pageNum, pageSize, keyword);
        return Result.ok(PageResult.of(page));
    }

    @GetMapping("/{id:\\d+}")
    public Result<PetOwner> getOwnerById(@PathVariable Long id) {
        SecurityUtils.assertOwnerOrStaff(id, petOwnerMapper);
        PetOwner owner = ownerService.getById(id);
        return Result.ok(owner);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('NURSE', 'ADMIN')")
    public Result<Boolean> createOwner(@Valid @RequestBody PetOwner owner) {
        boolean saved = ownerService.save(owner);
        return Result.ok(saved);
    }

    @PutMapping("/{id:\\d+}")
    public Result<Boolean> updateOwner(@PathVariable Long id, @Valid @RequestBody PetOwner owner) {
        SecurityUtils.assertOwnerOrStaff(id, petOwnerMapper);
        owner.setId(id);
        boolean updated = ownerService.updateById(owner);
        return Result.ok(updated);
    }

    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Boolean> deleteOwner(@PathVariable Long id) {
        boolean removed = ownerService.removeById(id);
        return Result.ok(removed);
    }

    @GetMapping("/{id:\\d+}/check-restriction")
    public Result<Boolean> checkRestriction(@PathVariable Long id) {
        SecurityUtils.assertOwnerOrStaff(id, petOwnerMapper);
        boolean restricted = ownerService.checkMissedRestriction(id);
        return Result.ok(restricted);
    }

    @GetMapping("/{ownerId:\\d+}/pets")
    public Result<List<PetInfo>> getPetsByOwnerId(@PathVariable Long ownerId) {
        SecurityUtils.assertOwnerOrStaff(ownerId, petOwnerMapper);
        List<PetInfo> pets = petService.getByOwnerId(ownerId);
        return Result.ok(pets);
    }

    @RequestMapping(value = "/{id:\\d+}/reset-miss-count", method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('NURSE', 'ADMIN')")
    public Result<Boolean> resetMissCount(@PathVariable Long id) {
        boolean updated = ownerService.lambdaUpdate()
                .set(PetOwner::getMissedCount, 0)
                .set(PetOwner::getRestrictExpireTime, null)
                .eq(PetOwner::getId, id)
                .update();
        return Result.ok("爽约次数已重置", updated);
    }
}
