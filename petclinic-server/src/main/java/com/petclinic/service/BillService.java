package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.BillPayRequest;
import com.petclinic.dto.BillRefundRequest;
import com.petclinic.entity.FinBill;
import com.petclinic.entity.FinBillItem;

import java.util.List;

/**
 * 门诊收费结算服务接口 (规则7: 先诊后付；未发药可退，已执行不可退)
 */
public interface BillService extends IService<FinBill> {

    /**
     * 自动汇总就诊发生的挂号费、处方药品费、检查费等生成收费单
     */
    FinBill generateBill(Long visitId);

    /**
     * 确认缴费结算 (模拟支付或线上扫码支付完成)
     */
    boolean payBill(BillPayRequest request);

    /**
     * 退费处理 (严格校验: 未发药可退，已执行项目不可退 规则7)
     */
    boolean refundBill(BillRefundRequest request);

    /**
     * 获取账单明细列表
     */
    List<FinBillItem> getBillItems(Long billId);

    /**
     * 分页查询账单
     */
    IPage<FinBill> getBillPage(int pageNum, int pageSize, String payStatus);
}
