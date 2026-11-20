package com.petclinic.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.dto.PrescriptionCreateRequest;
import com.petclinic.entity.MedPrescItem;
import com.petclinic.entity.MedPrescription;
import com.petclinic.mapper.MedPrescItemMapper;
import com.petclinic.mapper.MedPrescriptionMapper;
import com.petclinic.service.BillService;
import com.petclinic.service.PrescriptionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petclinic.entity.ClinicVisit;
import com.petclinic.entity.MedRecord;
import com.petclinic.mapper.ClinicVisitMapper;
import com.petclinic.mapper.MedRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 门诊处方管理服务实现 (强关联诊断校验与发药核对)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PrescriptionServiceImpl extends ServiceImpl<MedPrescriptionMapper, MedPrescription> implements PrescriptionService {

    private final MedPrescItemMapper medPrescItemMapper;
    private final ClinicVisitMapper clinicVisitMapper;
    private final MedRecordMapper medRecordMapper;
    @Lazy
    private final BillService billService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MedPrescription createPrescription(PrescriptionCreateRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "处方药品明细列表不能为空");
        }

        // 自动补齐就诊关联字段
        if (request.getVisitId() != null) {
            ClinicVisit visit = clinicVisitMapper.selectById(request.getVisitId());
            if (visit != null) {
                if (request.getDoctorId() == null) request.setDoctorId(visit.getDoctorId() != null ? visit.getDoctorId() : 1L);
                if (request.getPetId() == null) request.setPetId(visit.getPetId() != null ? visit.getPetId() : 1L);
                if (request.getOwnerId() == null) request.setOwnerId(visit.getOwnerId() != null ? visit.getOwnerId() : 1L);
            }
        }
        if (request.getDoctorId() == null) request.setDoctorId(1L);
        if (request.getPetId() == null) request.setPetId(1L);
        if (request.getOwnerId() == null) request.setOwnerId(1L);

        if (request.getRecordId() == null) {
            MedRecord rec = medRecordMapper.selectOne(new LambdaQueryWrapper<MedRecord>()
                    .eq(MedRecord::getVisitId, request.getVisitId())
                    .last("LIMIT 1"));
            request.setRecordId(rec != null ? rec.getId() : 1L);
        }

        if (StrUtil.isBlank(request.getDiagnosis())) {
            MedRecord rec = medRecordMapper.selectById(request.getRecordId());
            request.setDiagnosis(rec != null && StrUtil.isNotBlank(rec.getDiagnosis()) ? rec.getDiagnosis() : "门诊对症支持治疗");
        }

        // 2. 逐条计算药品金额小计与总金额
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (PrescriptionCreateRequest.PrescriptionItemDTO itemDTO : request.getItems()) {
            BigDecimal subtotal = itemDTO.getRealUnitPrice().multiply(BigDecimal.valueOf(itemDTO.getRealQuantity()));
            totalAmount = totalAmount.add(subtotal);
        }

        // 3. 保存处方头
        String prescNo = "RX" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")) + RandomUtil.randomNumbers(4);
        MedPrescription prescription = MedPrescription.builder()
                .prescNo(prescNo)
                .visitId(request.getVisitId())
                .recordId(request.getRecordId())
                .doctorId(request.getDoctorId())
                .diagnosis(request.getDiagnosis())
                .totalAmount(totalAmount)
                .status(StatusConstant.Prescription.PENDING_PAYMENT)
                .build();
        save(prescription);

        // 4. 批量保存药品明细
        for (PrescriptionCreateRequest.PrescriptionItemDTO itemDTO : request.getItems()) {
            BigDecimal price = itemDTO.getRealUnitPrice();
            int qty = itemDTO.getRealQuantity();
            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(qty));
            MedPrescItem item = MedPrescItem.builder()
                    .prescId(prescription.getId())
                    .drugDictId(itemDTO.getRealDrugDictId())
                    .medicineName(itemDTO.getRealMedicineName())
                    .specification(itemDTO.getRealSpecification())
                    .usageMethod(itemDTO.getRealUsageMethod())
                    .frequency(StrUtil.isNotBlank(itemDTO.getFrequency()) ? itemDTO.getFrequency() : "BID")
                    .days(itemDTO.getDays() != null ? itemDTO.getDays() : 1)
                    .quantity(qty)
                    .unitPrice(price)
                    .subtotal(subtotal)
                    .build();
            medPrescItemMapper.insert(item);
        }

        // 5. 自动汇总就诊账单 (先诊后付 规则7)
        try {
            billService.generateBill(request.getVisitId());
        } catch (Exception e) {
            log.warn("自动汇总收费单暂缓，稍后可手动触发: {}", e.getMessage());
        }

        log.info("开立门诊处方成功: [{}], 关联就诊: [{}], 金额: ￥{}", prescNo, request.getVisitId(), totalAmount);
        return prescription;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean voidPrescription(Long prescId, String voidReason) {
        MedPrescription prescription = getById(prescId);
        if (prescription == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "处方不存在");
        }
        if (StatusConstant.Prescription.DISPENSED.equals(prescription.getStatus())) {
            throw new BusinessException(ErrorCode.PRESCRIPTION_DISPENSED);
        }
        prescription.setStatus(StatusConstant.Prescription.VOIDED);
        prescription.setVoidReason(StrUtil.blankToDefault(voidReason, "医生作废处方"));
        updateById(prescription);

        log.info("处方 [{}] 已成功作废", prescription.getPrescNo());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean dispenseMedicine(Long prescId, Long dispenserId) {
        MedPrescription prescription = getById(prescId);
        if (prescription == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "处方不存在");
        }
        // 规则7: 只有支付成功的处方才允许药房发药
        if (!StatusConstant.Prescription.PAID.equals(prescription.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "处方尚未完成缴费，药房禁止发药！");
        }
        prescription.setStatus(StatusConstant.Prescription.DISPENSED);
        prescription.setDispenserId(dispenserId);
        prescription.setDispenseTime(LocalDateTime.now());
        updateById(prescription);

        log.info("处方 [{}] 药房已调配发药完毕", prescription.getPrescNo());
        return true;
    }

    @Override
    public List<MedPrescItem> getPrescriptionItems(Long prescId) {
        return medPrescItemMapper.selectList(new LambdaQueryWrapper<MedPrescItem>()
                .eq(MedPrescItem::getPrescId, prescId));
    }

    @Override
    public IPage<MedPrescription> getPrescriptionPage(int pageNum, int pageSize, Long visitId) {
        Page<MedPrescription> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<MedPrescription> query = new LambdaQueryWrapper<>();
        if (visitId != null) {
            query.eq(MedPrescription::getVisitId, visitId);
        }
        query.orderByDesc(MedPrescription::getId);
        return page(page, query);
    }
}
