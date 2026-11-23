package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.PetInfo;
import com.petclinic.entity.PetOwner;
import com.petclinic.service.OwnerService;
import com.petclinic.service.PetService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宠物主客户管理控制器
 */
@RestController
@RequestMapping("/api/v1/owners")
@RequiredArgsConstructor
public class OwnerController {

    private final OwnerService ownerService;
    private final PetService petService;

    /**
     * 分页查询宠物主客户列表 (兼容 /page, /list 与直接路径)
     */
    @GetMapping({"", "/page", "/list"})
    public Result<PageResult<PetOwner>> listOwners(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword) {
        IPage<PetOwner> page = ownerService.getOwnerPage(pageNum, pageSize, keyword);
        return Result.ok(PageResult.of(page));
    }

    /**
     * 查询指定客户详情 (限定数字正则防止截胡)
     */
    @GetMapping("/{id:\\d+}")
    public Result<PetOwner> getOwnerById(@PathVariable Long id) {
        PetOwner owner = ownerService.getById(id);
        return Result.ok(owner);
    }

    /**
     * 新增客户档案
     */
    @PostMapping
    public Result<Boolean> createOwner(@RequestBody PetOwner owner) {
        boolean saved = ownerService.save(owner);
        return Result.ok(saved);
    }

    /**
     * 更新客户档案
     */
    @PutMapping("/{id:\\d+}")
    public Result<Boolean> updateOwner(@PathVariable Long id, @RequestBody PetOwner owner) {
        owner.setId(id);
        boolean updated = ownerService.updateById(owner);
        return Result.ok(updated);
    }

    /**
     * 逻辑删除客户档案
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Boolean> deleteOwner(@PathVariable Long id) {
        boolean removed = ownerService.removeById(id);
        return Result.ok(removed);
    }

    /**
     * 校验客户爽约限约状态 (规则2: 爽约2次限约7天)
     */
    @GetMapping("/{id:\\d+}/check-restriction")
    public Result<Boolean> checkRestriction(@PathVariable Long id) {
        boolean restricted = ownerService.checkMissedRestriction(id);
        return Result.ok(restricted);
    }

    /**
     * 查询指定客户名下的所有宠物
     */
    @GetMapping("/{ownerId:\\d+}/pets")
    public Result<List<PetInfo>> getPetsByOwnerId(@PathVariable Long ownerId) {
        List<PetInfo> pets = petService.getByOwnerId(ownerId);
        return Result.ok(pets);
    }

    /**
     * 重置客户爽约次数与限制 (兼容 PUT 与 POST)
     */
    @RequestMapping(value = "/{id:\\d+}/reset-miss-count", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<Boolean> resetMissCount(@PathVariable Long id) {
        boolean updated = ownerService.lambdaUpdate()
                .set(PetOwner::getMissedCount, 0)
                .set(PetOwner::getRestrictExpireTime, null)
                .eq(PetOwner::getId, id)
                .update();
        return Result.ok("爽约次数已重置", updated);
    }
}
