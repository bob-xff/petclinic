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

    FinBill generateBill(Long visitId);

    boolean payBill(BillPayRequest request);

    boolean refundBill(BillRefundRequest request);

    List<FinBillItem> getBillItems(Long billId);

    FinBill getBillDetailById(Long id);

    IPage<FinBill> getBillPage(int pageNum, int pageSize, String payStatus);

    IPage<FinBill> getOwnerBillPage(Long ownerId, int pageNum, int pageSize, String payStatus);
}
