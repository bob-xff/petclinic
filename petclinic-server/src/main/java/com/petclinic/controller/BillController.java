package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.BillPayRequest;
import com.petclinic.dto.BillRefundRequest;
import com.petclinic.entity.FinBill;
import com.petclinic.entity.FinBillItem;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.BillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 门诊收费结账与退费控制器 (规则7: 先诊后付；未发药可退，已执行不可退)
 */
@RestController
@RequestMapping("/api/v1/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;
    private final PetOwnerMapper petOwnerMapper;

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('NURSE', 'DOCTOR', 'ADMIN')")
    public Result<FinBill> generateBill(@RequestParam Long visitId) {
        FinBill bill = billService.generateBill(visitId);
        return Result.ok("账单生成成功", bill);
    }

    @RequestMapping(value = {"/pay", "/{id:\\d+}/pay"}, method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<Boolean> payBill(
            @PathVariable(required = false) Long id,
            @Valid @RequestBody BillPayRequest request) {
        if (id != null && request.getBillId() == null) {
            request.setBillId(id);
        }
        if (request.getBillId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "账单ID不能为空");
        }
        FinBill bill = billService.getById(request.getBillId());
        if (bill == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "账单不存在");
        }
        SecurityUtils.assertOwnerOrStaff(bill.getOwnerId(), petOwnerMapper);
        if (request.getCashierId() == null && SecurityUtils.isStaff()) {
            request.setCashierId(SecurityUtils.getCurrentUserId());
        }
        boolean paid = billService.payBill(request);
        return Result.ok("缴费结算成功", paid);
    }

    @RequestMapping(value = {"/refund", "/{id:\\d+}/refund"}, method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('NURSE', 'ADMIN')")
    public Result<Boolean> refundBill(
            @PathVariable(required = false) Long id,
            @Valid @RequestBody BillRefundRequest request) {
        if (id != null && request.getBillId() == null) {
            request.setBillId(id);
        }
        if (request.getBillId() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "账单ID不能为空");
        }
        boolean refunded = billService.refundBill(request);
        return Result.ok("退款处理成功", refunded);
    }

    @GetMapping("/visit/{visitId:\\d+}")
    public Result<FinBill> getBillByVisitId(@PathVariable Long visitId) {
        FinBill raw = billService.lambdaQuery().eq(FinBill::getVisitId, visitId).one();
        FinBill bill = raw != null ? billService.getBillDetailById(raw.getId()) : null;
        if (bill != null) {
            SecurityUtils.assertOwnerOrStaff(bill.getOwnerId(), petOwnerMapper);
        }
        return Result.ok(bill);
    }

    @GetMapping("/{id:\\d+}/items")
    public Result<List<FinBillItem>> getBillItems(@PathVariable Long id) {
        FinBill bill = billService.getById(id);
        if (bill != null) {
            SecurityUtils.assertOwnerOrStaff(bill.getOwnerId(), petOwnerMapper);
        }
        List<FinBillItem> items = billService.getBillItems(id);
        return Result.ok(items);
    }

    @GetMapping("/{id:\\d+}")
    public Result<FinBill> getBillById(@PathVariable Long id) {
        FinBill bill = billService.getBillDetailById(id);
        if (bill != null) {
            SecurityUtils.assertOwnerOrStaff(bill.getOwnerId(), petOwnerMapper);
        }
        return Result.ok(bill);
    }

    @GetMapping({"", "/page", "/list"})
    public Result<PageResult<FinBill>> listBills(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String payStatus,
            @RequestParam(required = false) String status) {
        String effectiveStatus = (status != null && !status.isBlank()) ? status : payStatus;
        if (SecurityUtils.isOwner()) {
            Long ownerId = SecurityUtils.resolveCurrentOwnerId(petOwnerMapper);
            IPage<FinBill> page = billService.getOwnerBillPage(ownerId, pageNum, pageSize, effectiveStatus);
            return Result.ok(PageResult.of(page));
        }
        IPage<FinBill> page = billService.getBillPage(pageNum, pageSize, effectiveStatus);
        return Result.ok(PageResult.of(page));
    }
}
