package com.petclinic.service.impl;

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
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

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
        } else if (StatusConstant.Bill.PAID.equalsIgnoreCase(bill.getPayStatus())) {
            return bill;
        }

        finBillItemMapper.delete(new LambdaQueryWrapper<FinBillItem>().eq(FinBillItem::getBillId, bill.getId()));

        BigDecimal total = BigDecimal.ZERO;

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
                        .refundable(1)
                        .refunded(0)
                        .build();
                finBillItemMapper.insert(billItem);
                total = total.add(item.getSubtotal());
            }
        }

        List<MedExamOrder> exams = medExamOrderMapper.selectList(new LambdaQueryWrapper<MedExamOrder>()
                .eq(MedExamOrder::getVisitId, visitId)
                .ne(MedExamOrder::getStatus, StatusConstant.ExamOrder.CANCELLED));

        for (MedExamOrder exam : exams) {
            BigDecimal examPrice = new BigDecimal("80.00");
            int isRefundable = StatusConstant.ExamOrder.EXECUTED.equals(exam.getStatus())
                    || StatusConstant.ExamOrder.REPORTED.equals(exam.getStatus()) ? 0 : 1;

            FinBillItem billItem = FinBillItem.builder()
                    .billId(bill.getId())
                    .itemType(StatusConstant.BillItemType.EXAM)
                    .itemName(exam.getExamName())
                    .unitPrice(examPrice)
                    .quantity(1)
                    .itemAmount(examPrice)
                    .refundable(isRefundable)
                    .refunded(0)
                    .build();
            finBillItemMapper.insert(billItem);
            total = total.add(examPrice);
        }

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
        if (StatusConstant.Bill.PAID.equalsIgnoreCase(bill.getPayStatus())) {
            log.warn("账单 [{}] 已经处于已支付状态，跳过重复支付", bill.getBillNo());
            return true;
        }
        if (StatusConstant.Bill.REFUNDED.equalsIgnoreCase(bill.getPayStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "已全额退款的账单不可再次支付");
        }

        bill.setPayStatus(StatusConstant.Bill.PAID);
        bill.setActualAmount(bill.getTotalAmount());
        bill.setPayChannel(request.resolvePayChannel());
        bill.setPayTime(LocalDateTime.now());
        bill.setCashierId(request.getCashierId());
        updateById(bill);

        medPrescriptionMapper.update(null, new LambdaUpdateWrapper<MedPrescription>()
                .set(MedPrescription::getStatus, StatusConstant.Prescription.PAID)
                .eq(MedPrescription::getVisitId, bill.getVisitId())
                .eq(MedPrescription::getStatus, StatusConstant.Prescription.PENDING_PAYMENT));

        medExamOrderMapper.update(null, new LambdaUpdateWrapper<MedExamOrder>()
                .set(MedExamOrder::getStatus, StatusConstant.ExamOrder.PAID)
                .eq(MedExamOrder::getVisitId, bill.getVisitId())
                .eq(MedExamOrder::getStatus, StatusConstant.ExamOrder.PENDING_PAYMENT));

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

        // 幂等与支付前置状态校验：未支付不可退款，已全额退款不可重复退款
        if (StatusConstant.Bill.UNPAID.equalsIgnoreCase(bill.getPayStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未支付账单无需办理退款");
        }
        if (StatusConstant.Bill.REFUNDED.equalsIgnoreCase(bill.getPayStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该账单已完成全额退款，禁止重复退款");
        }

        // 查询该就诊单下已执行检查与已发药处方（防止支付后才执行/发药导致的 refundable=1 状态滞后）
        boolean hasExecutedExam = medExamOrderMapper.selectCount(new LambdaQueryWrapper<MedExamOrder>()
                .eq(MedExamOrder::getVisitId, bill.getVisitId())
                .in(MedExamOrder::getStatus, StatusConstant.ExamOrder.EXECUTED, StatusConstant.ExamOrder.REPORTED)) > 0;
        boolean hasDispensedMed = medPrescriptionMapper.selectCount(new LambdaQueryWrapper<MedPrescription>()
                .eq(MedPrescription::getVisitId, bill.getVisitId())
                .eq(MedPrescription::getStatus, StatusConstant.Prescription.DISPENSED)) > 0;

        // 单项退款校验 (规则7)
        if (request.getBillItemId() != null) {
            FinBillItem item = finBillItemMapper.selectById(request.getBillItemId());
            if (item == null || !bill.getId().equals(item.getBillId())) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "目标收费明细项不存在或不属于该账单");
            }
            if (item.getRefunded() != null && item.getRefunded() == 1) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "该项目已办理退款，请勿重复操作");
            }
            boolean lockedByExec = StatusConstant.BillItemType.EXAM.equals(item.getItemType()) && hasExecutedExam;
            boolean lockedByDispense = StatusConstant.BillItemType.MEDICINE.equals(item.getItemType()) && hasDispensedMed;
            if (item.getRefundable() == null || item.getRefundable() != 1 || lockedByExec || lockedByDispense) {
                throw new BusinessException(ErrorCode.EXAM_ALREADY_EXECUTED, "该项目已执行或已发药，严格不可退费！");
            }
            item.setRefunded(1);
            finBillItemMapper.updateById(item);

            long remainingCount = finBillItemMapper.selectCount(new LambdaQueryWrapper<FinBillItem>()
                    .eq(FinBillItem::getBillId, bill.getId())
                    .eq(FinBillItem::getRefunded, 0));
            bill.setPayStatus(remainingCount == 0 ? StatusConstant.Bill.REFUNDED : StatusConstant.Bill.PARTIAL_REFUNDED);
            updateById(bill);
            log.info("账单明细项 [{}] 已办理单项退款", item.getItemName());
            return true;
        }

        // 全单退款校验
        List<FinBillItem> items = finBillItemMapper.selectList(new LambdaQueryWrapper<FinBillItem>()
                .eq(FinBillItem::getBillId, bill.getId()));
        List<FinBillItem> unrefundedItems = items.stream()
                .filter(i -> i.getRefunded() == null || i.getRefunded() == 0)
                .toList();
        if (unrefundedItems.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "账单下已无可退项目");
        }
        for (FinBillItem item : unrefundedItems) {
            boolean lockedByExec = StatusConstant.BillItemType.EXAM.equals(item.getItemType()) && hasExecutedExam;
            boolean lockedByDispense = StatusConstant.BillItemType.MEDICINE.equals(item.getItemType()) && hasDispensedMed;
            if (item.getRefundable() == null || item.getRefundable() != 1 || lockedByExec || lockedByDispense) {
                throw new BusinessException(ErrorCode.EXAM_ALREADY_EXECUTED,
                        "账单中包含已执行检验或已发药品 [" + item.getItemName() + "]，无法办理全额退款！");
            }
        }
        for (FinBillItem item : unrefundedItems) {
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
    public FinBill getBillDetailById(Long id) {
        FinBill bill = getById(id);
        if (bill != null) {
            enrichBillDetailsBatch(Collections.singletonList(bill));
        }
        return bill;
    }

    @Override
    public IPage<FinBill> getBillPage(int pageNum, int pageSize, String payStatus) {
        return getOwnerBillPage(null, pageNum, pageSize, payStatus);
    }

    @Override
    public IPage<FinBill> getOwnerBillPage(Long ownerId, int pageNum, int pageSize, String payStatus) {
        Page<FinBill> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<FinBill> query = new LambdaQueryWrapper<>();
        if (ownerId != null) {
            query.eq(FinBill::getOwnerId, ownerId);
        }
        if (StrUtil.isNotBlank(payStatus)) {
            query.eq(FinBill::getPayStatus, payStatus);
        }
        query.orderByDesc(FinBill::getId);
        IPage<FinBill> resultPage = page(page, query);
        if (resultPage.getRecords() != null) {
            enrichBillDetailsBatch(resultPage.getRecords());
        }
        return resultPage;
    }

    private void enrichBillDetailsBatch(List<FinBill> bills) {
        if (bills == null || bills.isEmpty()) return;

        Set<Long> visitIds = bills.stream().map(FinBill::getVisitId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> ownerIds = bills.stream().map(FinBill::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, ClinicVisit> visitMap = visitIds.isEmpty() ? Collections.emptyMap() :
                clinicVisitMapper.selectBatchIds(visitIds).stream().collect(Collectors.toMap(ClinicVisit::getId, Function.identity(), (a, b) -> a));

        Set<Long> petIds = visitMap.values().stream().map(ClinicVisit::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> doctorIds = visitMap.values().stream().map(ClinicVisit::getDoctorId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, PetInfo> petMap = petIds.isEmpty() ? Collections.emptyMap() :
                petInfoMapper.selectBatchIds(petIds).stream().collect(Collectors.toMap(PetInfo::getId, Function.identity(), (a, b) -> a));

        Map<Long, PetOwner> ownerMap = ownerIds.isEmpty() ? Collections.emptyMap() :
                petOwnerMapper.selectBatchIds(ownerIds).stream().collect(Collectors.toMap(PetOwner::getId, Function.identity(), (a, b) -> a));

        Map<Long, ClinicDoctor> doctorMap = doctorIds.isEmpty() ? Collections.emptyMap() :
                clinicDoctorMapper.selectBatchIds(doctorIds).stream().collect(Collectors.toMap(ClinicDoctor::getId, Function.identity(), (a, b) -> a));

        Set<Long> userIds = new HashSet<>();
        ownerMap.values().stream().map(PetOwner::getUserId).filter(Objects::nonNull).forEach(userIds::add);
        doctorMap.values().stream().map(ClinicDoctor::getUserId).filter(Objects::nonNull).forEach(userIds::add);

        Map<Long, SysUser> userMap = userIds.isEmpty() ? Collections.emptyMap() :
                sysUserMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));

        for (FinBill bill : bills) {
            if (bill == null) continue;
            bill.setBillNumber(bill.getBillNo());

            ClinicVisit visit = visitMap.get(bill.getVisitId());
            if (visit != null) {
                PetInfo pet = petMap.get(visit.getPetId());
                if (pet != null) {
                    bill.setPetName(pet.getName());
                    bill.setSpecies(pet.getSpecies());
                }
                ClinicDoctor doc = doctorMap.get(visit.getDoctorId());
                if (doc != null && doc.getUserId() != null) {
                    SysUser u = userMap.get(doc.getUserId());
                    if (u != null) {
                        bill.setDoctorName(u.getRealName());
                    }
                }
            }
            PetOwner owner = ownerMap.get(bill.getOwnerId());
            if (owner != null && owner.getUserId() != null) {
                SysUser user = userMap.get(owner.getUserId());
                if (user != null) {
                    bill.setOwnerName(user.getRealName());
                    bill.setOwnerPhone(user.getPhone());
                }
            }
        }
    }
}
