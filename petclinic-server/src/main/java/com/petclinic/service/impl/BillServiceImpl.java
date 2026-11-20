package com.petclinic.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.dto.BillPayRequest;
import com.petclinic.dto.BillRefundRequest;
import com.petclinic.entity.*;
import com.petclinic.mapper.*;
import com.petclinic.service.BillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 门诊收费结算服务实现 (先诊后付闭环控制与退费质控)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillServiceImpl extends ServiceImpl<FinBillMapper, FinBill> implements BillService {

    private final FinBillItemMapper finBillItemMapper;
    private final ClinicVisitMapper clinicVisitMapper;
    private final MedPrescriptionMapper medPrescriptionMapper;
    private final MedPrescItemMapper medPrescItemMapper;
    private final MedExamOrderMapper medExamOrderMapper;
    private final PetInfoMapper petInfoMapper;
    private final PetOwnerMapper petOwnerMapper;
    private final SysUserMapper sysUserMapper;
    private final ClinicDoctorMapper clinicDoctorMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FinBill generateBill(Long visitId) {
        ClinicVisit visit = clinicVisitMapper.selectById(visitId);
        if (visit == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "目标就诊记录不存在");
        }

        FinBill bill = lambdaQuery().eq(FinBill::getVisitId, visitId).one();
        if (bill == null) {
            String billNo = "BIL" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")) + RandomUtil.randomNumbers(4);
            bill = FinBill.builder()
                    .billNo(billNo)
                    .visitId(visitId)
                    .ownerId(visit.getOwnerId())
                    .totalAmount(BigDecimal.ZERO)
                    .actualAmount(BigDecimal.ZERO)
                    .payChannel("MOCK")
                    .payStatus(StatusConstant.Bill.UNPAID)
                    .build();
            save(bill);
        } else if (StatusConstant.Bill.PAID.equals(bill.getPayStatus())) {
            return bill; // 已支付账单不重复覆盖
        }

        // 清理旧未付明细项，重新汇总
        finBillItemMapper.delete(new LambdaQueryWrapper<FinBillItem>().eq(FinBillItem::getBillId, bill.getId()));

        BigDecimal total = BigDecimal.ZERO;

        // 1. 汇总处方药明细
        List<MedPrescription> prescriptions = medPrescriptionMapper.selectList(new LambdaQueryWrapper<MedPrescription>()
                .eq(MedPrescription::getVisitId, visitId)
                .ne(MedPrescription::getStatus, StatusConstant.Prescription.VOIDED));

        for (MedPrescription presc : prescriptions) {
            List<MedPrescItem> prescItems = medPrescItemMapper.selectList(new LambdaQueryWrapper<MedPrescItem>()
                    .eq(MedPrescItem::getPrescId, presc.getId()));
            for (MedPrescItem item : prescItems) {
                FinBillItem billItem = FinBillItem.builder()
                        .billId(bill.getId())
                        .itemType(StatusConstant.BillItemType.MEDICINE)
                        .itemName(item.getMedicineName())
                        .unitPrice(item.getUnitPrice())
                        .quantity(item.getQuantity())
                        .itemAmount(item.getSubtotal())
                        .refundable(1) // 未发药可退
                        .refunded(0)
                        .build();
                finBillItemMapper.insert(billItem);
                total = total.add(item.getSubtotal());
            }
        }

        // 2. 汇总检验检查费用
        List<MedExamOrder> exams = medExamOrderMapper.selectList(new LambdaQueryWrapper<MedExamOrder>()
                .eq(MedExamOrder::getVisitId, visitId)
                .ne(MedExamOrder::getStatus, StatusConstant.ExamOrder.CANCELLED));

        for (MedExamOrder exam : exams) {
            BigDecimal examPrice = new BigDecimal("80.00"); // 演示标准检查费
            int isRefundable = StatusConstant.ExamOrder.EXECUTED.equals(exam.getStatus())
                    || StatusConstant.ExamOrder.REPORTED.equals(exam.getStatus()) ? 0 : 1;

            FinBillItem billItem = FinBillItem.builder()
                    .billId(bill.getId())
                    .itemType(StatusConstant.BillItemType.EXAM)
                    .itemName(exam.getExamName())
                    .unitPrice(examPrice)
                    .quantity(1)
                    .itemAmount(examPrice)
                    .refundable(isRefundable) // 规则7: 已执行不可退
                    .refunded(0)
                    .build();
            finBillItemMapper.insert(billItem);
            total = total.add(examPrice);
        }

        // 3. 基础门诊挂号诊查费
        BigDecimal consultFee = new BigDecimal("20.00");
        FinBillItem consultItem = FinBillItem.builder()
                .billId(bill.getId())
                .itemType(StatusConstant.BillItemType.REGISTRATION)
                .itemName("门诊基础诊查费")
                .unitPrice(consultFee)
                .quantity(1)
                .itemAmount(consultFee)
                .refundable(1)
                .refunded(0)
                .build();
        finBillItemMapper.insert(consultItem);
        total = total.add(consultFee);

        bill.setTotalAmount(total);
        updateById(bill);

        log.info("就诊单 [{}] 收费单重新汇总成功: [{}], 应收总额: ￥{}", visitId, bill.getBillNo(), total);
        return bill;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean payBill(BillPayRequest request) {
        FinBill bill = getById(request.getBillId());
        if (bill == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "账单不存在");
        }
        if (StatusConstant.Bill.PAID.equals(bill.getPayStatus())) {
            log.warn("账单 [{}] 已经处于已支付状态，跳过重复支付", bill.getBillNo());
            return true;
        }

        // 1. 更新账单为已支付
        bill.setPayStatus(StatusConstant.Bill.PAID);
        bill.setActualAmount(bill.getTotalAmount());
        bill.setPayChannel(StrUtil.blankToDefault(request.getPayChannel(), "MOCK"));
        bill.setPayTime(LocalDateTime.now());
        bill.setCashierId(request.getCashierId());
        updateById(bill);

        // 2. 规则7联动: 解锁处方状态为已缴费待发药
        medPrescriptionMapper.update(null, new LambdaUpdateWrapper<MedPrescription>()
                .set(MedPrescription::getStatus, StatusConstant.Prescription.PAID)
                .eq(MedPrescription::getVisitId, bill.getVisitId())
                .eq(MedPrescription::getStatus, StatusConstant.Prescription.PENDING_PAYMENT));

        // 3. 解锁检验检查状态为已缴费待检查
        medExamOrderMapper.update(null, new LambdaUpdateWrapper<MedExamOrder>()
                .set(MedExamOrder::getStatus, StatusConstant.ExamOrder.PAID)
                .eq(MedExamOrder::getVisitId, bill.getVisitId())
                .eq(MedExamOrder::getStatus, StatusConstant.ExamOrder.PENDING_PAYMENT));

        // 4. 驱动就诊单流转为已完成 (finished)
        clinicVisitMapper.update(null, new LambdaUpdateWrapper<ClinicVisit>()
                .set(ClinicVisit::getStatus, StatusConstant.Visit.FINISHED)
                .set(ClinicVisit::getFinishTime, LocalDateTime.now())
                .eq(ClinicVisit::getId, bill.getVisitId()));

        log.info("账单 [{}] 支付完成，处方发药与检验执行权已解锁", bill.getBillNo());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean refundBill(BillRefundRequest request) {
        FinBill bill = getById(request.getBillId());
        if (bill == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "账单不存在");
        }

        // 规则7退款控制: 检查单项是否支持退款
        if (request.getBillItemId() != null) {
            FinBillItem item = finBillItemMapper.selectById(request.getBillItemId());
            if (item == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "目标收费明细项不存在");
            }
            if (item.getRefundable() != 1) {
                throw new BusinessException(ErrorCode.EXAM_ALREADY_EXECUTED, "该项目已执行或已发药，严格不可退费！");
            }
            item.setRefunded(1);
            finBillItemMapper.updateById(item);

            bill.setPayStatus(StatusConstant.Bill.PARTIAL_REFUNDED);
            updateById(bill);
            log.info("账单明细项 [{}] 已办理单项退款", item.getItemName());
            return true;
        }

        // 全单退款校验
        List<FinBillItem> items = finBillItemMapper.selectList(new LambdaQueryWrapper<FinBillItem>()
                .eq(FinBillItem::getBillId, bill.getId()));
        for (FinBillItem item : items) {
            if (item.getRefundable() != 1 && item.getRefunded() == 0) {
                throw new BusinessException(ErrorCode.EXAM_ALREADY_EXECUTED,
                        "账单中包含已执行检验或已发药品 [" + item.getItemName() + "]，无法办理全额退款！");
            }
            item.setRefunded(1);
            finBillItemMapper.updateById(item);
        }

        bill.setPayStatus(StatusConstant.Bill.REFUNDED);
        updateById(bill);
        log.info("账单 [{}] 已办理全额退款", bill.getBillNo());
        return true;
    }

    @Override
    public List<FinBillItem> getBillItems(Long billId) {
        return finBillItemMapper.selectList(new LambdaQueryWrapper<FinBillItem>()
                .eq(FinBillItem::getBillId, billId));
    }

    @Override
    public IPage<FinBill> getBillPage(int pageNum, int pageSize, String payStatus) {
        Page<FinBill> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<FinBill> query = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(payStatus)) {
            query.eq(FinBill::getPayStatus, payStatus);
        }
        query.orderByDesc(FinBill::getId);
        IPage<FinBill> resultPage = page(page, query);
        if (resultPage.getRecords() != null) {
            resultPage.getRecords().forEach(this::enrichBillDetails);
        }
        return resultPage;
    }

    private void enrichBillDetails(FinBill bill) {
        if (bill == null) return;
        bill.setBillNumber(bill.getBillNo());
        if (bill.getVisitId() != null) {
            ClinicVisit visit = clinicVisitMapper.selectById(bill.getVisitId());
            if (visit != null) {
                if (visit.getPetId() != null) {
                    PetInfo pet = petInfoMapper.selectById(visit.getPetId());
                    if (pet != null) {
                        bill.setPetName(pet.getName());
                        bill.setSpecies(pet.getSpecies());
                    }
                }
                if (visit.getDoctorId() != null) {
                    ClinicDoctor doc = clinicDoctorMapper.selectById(visit.getDoctorId());
                    if (doc != null && doc.getUserId() != null) {
                        SysUser u = sysUserMapper.selectById(doc.getUserId());
                        if (u != null) {
                            bill.setDoctorName(u.getRealName());
                        }
                    }
                }
            }
        }
        if (bill.getOwnerId() != null) {
            PetOwner owner = petOwnerMapper.selectById(bill.getOwnerId());
            if (owner != null && owner.getUserId() != null) {
                SysUser user = sysUserMapper.selectById(owner.getUserId());
                if (user != null) {
                    bill.setOwnerName(user.getRealName());
                    bill.setOwnerPhone(user.getPhone());
                }
            }
        }
    }
}
