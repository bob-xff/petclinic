package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.BillPayRequest;
import com.petclinic.dto.BillRefundRequest;
import com.petclinic.entity.FinBill;
import com.petclinic.entity.FinBillItem;
import com.petclinic.service.BillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMethod;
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

    /**
     * 生成就诊费用总账单 (自动汇总结诊处方与检查项目)
     */
    @PostMapping("/generate")
    public Result<FinBill> generateBill(@RequestParam Long visitId) {
        FinBill bill = billService.generateBill(visitId);
        return Result.ok("账单生成成功", bill);
    }

    /**
     * 确认结算支付 (模拟支付 / 在线支付闭环)
     */
    @RequestMapping(value = {"/pay", "/{id:\\d+}/pay"}, method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<Boolean> payBill(
            @PathVariable(required = false) Long id,
            @RequestBody BillPayRequest request) {
        if (id != null && request.getBillId() == null) {
            request.setBillId(id);
        }
        boolean paid = billService.payBill(request);
        return Result.ok("缴费结算成功", paid);
    }

    /**
     * 门诊项目退款申请 (规则7: 严格校验未发药与未执行)
     */
    @RequestMapping(value = {"/refund", "/{id:\\d+}/refund"}, method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<Boolean> refundBill(
            @PathVariable(required = false) Long id,
            @RequestBody BillRefundRequest request) {
        if (id != null && request.getBillId() == null) {
            request.setBillId(id);
        }
        boolean refunded = billService.refundBill(request);
        return Result.ok("退款处理成功", refunded);
    }

    /**
     * 根据就诊ID查询账单
     */
    @GetMapping("/visit/{visitId:\\d+}")
    public Result<FinBill> getBillByVisitId(@PathVariable Long visitId) {
        FinBill bill = billService.lambdaQuery().eq(FinBill::getVisitId, visitId).one();
        return Result.ok(bill);
    }

    /**
     * 查询账单收费明细项列表
     */
    @GetMapping("/{id:\\d+}/items")
    public Result<List<FinBillItem>> getBillItems(@PathVariable Long id) {
        List<FinBillItem> items = billService.getBillItems(id);
        return Result.ok(items);
    }

    /**
     * 查询账单详情
     */
    @GetMapping("/{id:\\d+}")
    public Result<FinBill> getBillById(@PathVariable Long id) {
        FinBill bill = billService.getById(id);
        return Result.ok(bill);
    }

    /**
     * 分页查询账单 (兼容 /page 和 /list 别名)
     */
    @GetMapping({"", "/page", "/list"})
    public Result<PageResult<FinBill>> listBills(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String payStatus,
            @RequestParam(required = false) String status) {
        String effectiveStatus = (status != null && !status.isBlank()) ? status : payStatus;
        IPage<FinBill> page = billService.getBillPage(pageNum, pageSize, effectiveStatus);
        return Result.ok(PageResult.of(page));
    }
}
