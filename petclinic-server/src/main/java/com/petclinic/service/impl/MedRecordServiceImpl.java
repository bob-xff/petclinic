package com.petclinic.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.dto.MedRecordCreateRequest;
import com.petclinic.dto.MedRecordLogRequest;
import com.petclinic.entity.ClinicDept;
import com.petclinic.entity.ClinicDoctor;
import com.petclinic.entity.ClinicVisit;
import com.petclinic.entity.MedExamOrder;
import com.petclinic.entity.MedPrescItem;
import com.petclinic.entity.MedPrescription;
import com.petclinic.entity.MedRecord;
import com.petclinic.entity.MedRecordLog;
import com.petclinic.entity.PetInfo;
import com.petclinic.entity.SysUser;
import com.petclinic.mapper.ClinicDeptMapper;
import com.petclinic.mapper.ClinicDoctorMapper;
import com.petclinic.mapper.ClinicVisitMapper;
import com.petclinic.mapper.MedExamOrderMapper;
import com.petclinic.mapper.MedPrescItemMapper;
import com.petclinic.mapper.MedPrescriptionMapper;
import com.petclinic.mapper.MedRecordLogMapper;
import com.petclinic.mapper.MedRecordMapper;
import com.petclinic.mapper.PetInfoMapper;
import com.petclinic.mapper.SysUserMapper;
import com.petclinic.service.MedRecordService;
import com.petclinic.service.PetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 电子病历服务实现 (严格执行病历提交后只读质控与追加审计日志)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MedRecordServiceImpl extends ServiceImpl<MedRecordMapper, MedRecord> implements MedRecordService {

    private final MedRecordLogMapper medRecordLogMapper;
    private final PetService petService;
    private final PetInfoMapper petInfoMapper;
    private final ClinicVisitMapper clinicVisitMapper;
    private final ClinicDoctorMapper clinicDoctorMapper;
    private final ClinicDeptMapper clinicDeptMapper;
    private final SysUserMapper sysUserMapper;
    private final MedPrescriptionMapper medPrescriptionMapper;
    private final MedPrescItemMapper medPrescItemMapper;
    private final MedExamOrderMapper medExamOrderMapper;

    private void fillMissingFieldsFromVisit(MedRecordCreateRequest request) {
        if (request.getVisitId() != null) {
            ClinicVisit visit = clinicVisitMapper.selectById(request.getVisitId());
            if (visit != null) {
                if (request.getPetId() == null) request.setPetId(visit.getPetId());
                if (request.getOwnerId() == null) request.setOwnerId(visit.getOwnerId());
                if (request.getDoctorId() == null) request.setDoctorId(visit.getDoctorId());
                if (request.getDeptId() == null) request.setDeptId(visit.getDeptId());
            }
        }
        if (request.getPetId() == null) request.setPetId(1L);
        if (request.getOwnerId() == null) request.setOwnerId(1L);
        if (request.getDoctorId() == null) request.setDoctorId(1L);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MedRecord saveDraft(MedRecordCreateRequest request) {
        fillMissingFieldsFromVisit(request);
        MedRecord existing = getRecordByVisitId(request.getVisitId());
        if (existing != null) {
            if (StatusConstant.MedRecord.SUBMITTED.equals(existing.getStatus())) {
                throw new BusinessException(ErrorCode.RECORD_SUBMITTED_LOCKED);
            }
            existing.setChiefComplaint(StrUtil.blankToDefault(request.getChiefComplaint(), ""));
            existing.setPresentIllness(StrUtil.blankToDefault(request.getPresentIllness(), ""));
            existing.setPhysicalExam(StrUtil.blankToDefault(request.getPhysicalExam(), ""));
            existing.setDiagnosis(StrUtil.blankToDefault(request.getDiagnosis(), ""));
            existing.setMedicalAdvice(StrUtil.blankToDefault(request.getMedicalAdvice(), ""));
            existing.setWeight(request.getWeight() != null ? request.getWeight() : BigDecimal.ZERO);
            updateById(existing);
            return existing;
        }

        MedRecord record = MedRecord.builder()
                .visitId(request.getVisitId())
                .petId(request.getPetId())
                .doctorId(request.getDoctorId())
                .chiefComplaint(StrUtil.blankToDefault(request.getChiefComplaint(), ""))
                .presentIllness(StrUtil.blankToDefault(request.getPresentIllness(), ""))
                .physicalExam(StrUtil.blankToDefault(request.getPhysicalExam(), ""))
                .diagnosis(StrUtil.blankToDefault(request.getDiagnosis(), ""))
                .medicalAdvice(StrUtil.blankToDefault(request.getMedicalAdvice(), ""))
                .weight(request.getWeight() != null ? request.getWeight() : BigDecimal.ZERO)
                .status(StatusConstant.MedRecord.DRAFT)
                .build();
        save(record);
        log.info("就诊单 [{}] 暂存病历草稿成功", request.getVisitId());
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MedRecord submitRecord(MedRecordCreateRequest request) {
        fillMissingFieldsFromVisit(request);
        if (StrUtil.isBlank(request.getChiefComplaint())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "主诉为必填项");
        }
        if (StrUtil.isBlank(request.getDiagnosis())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "诊断结论为必填项");
        }
        if (request.getWeight() == null || request.getWeight().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "就诊体重必须大于0（用于用药安全）");
        }

        MedRecord existing = getRecordByVisitId(request.getVisitId());
        if (existing != null && StatusConstant.MedRecord.SUBMITTED.equals(existing.getStatus())) {
            throw new BusinessException(ErrorCode.RECORD_SUBMITTED_LOCKED);
        }

        MedRecord record = existing != null ? existing : new MedRecord();
        record.setVisitId(request.getVisitId());
        record.setPetId(request.getPetId());
        record.setDoctorId(request.getDoctorId());
        record.setChiefComplaint(request.getChiefComplaint());
        record.setPresentIllness(StrUtil.blankToDefault(request.getPresentIllness(), ""));
        record.setPhysicalExam(StrUtil.blankToDefault(request.getPhysicalExam(), ""));
        record.setDiagnosis(request.getDiagnosis());
        record.setMedicalAdvice(StrUtil.blankToDefault(request.getMedicalAdvice(), ""));
        record.setWeight(request.getWeight());
        record.setStatus(StatusConstant.MedRecord.SUBMITTED);
        record.setSubmittedTime(LocalDateTime.now());

        if (existing != null) {
            updateById(record);
        } else {
            save(record);
        }

        petService.lambdaUpdate()
                .set(PetInfo::getWeight, request.getWeight())
                .eq(PetInfo::getId, request.getPetId())
                .update();

        ClinicVisit visit = clinicVisitMapper.selectById(request.getVisitId());
        if (visit != null) {
            visit.setStatus(StatusConstant.Visit.TO_PAY);
            if (request.getRevisitDate() != null) {
                visit.setFollowUpDate(request.getRevisitDate());
                visit.setFollowUpNote(request.getMedicalAdvice());
            }
            clinicVisitMapper.updateById(visit);
        }

        log.info("就诊单 [{}] 病历正式提交归档锁定，宠物体重已同步更新为: {} kg", request.getVisitId(), request.getWeight());
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MedRecordLog addModifyLog(MedRecordLogRequest request) {
        MedRecord record = getById(request.getRecordId());
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "目标病历不存在");
        }

        MedRecordLog recordLog = MedRecordLog.builder()
                .recordId(request.getRecordId())
                .doctorId(request.getDoctorId())
                .content(request.getAppendContent())
                .logType(StrUtil.blankToDefault(request.getModifyReason(), "SUPPLEMENT"))
                .build();
        medRecordLogMapper.insert(recordLog);

        log.info("病历 [{}] 成功追加质控修正记录", request.getRecordId());
        return recordLog;
    }

    @Override
    public MedRecord getRecordDetail(Long recordId) {
        MedRecord record = getById(recordId);
        if (record == null) return null;
        List<MedRecordLog> logs = medRecordLogMapper.selectList(new LambdaQueryWrapper<MedRecordLog>()
                .eq(MedRecordLog::getRecordId, recordId)
                .orderByDesc(MedRecordLog::getCreateTime));
        record.setLogs(logs);
        enrichRecords(Collections.singletonList(record), true);
        return record;
    }

    @Override
    public MedRecord getRecordByVisitId(Long visitId) {
        return lambdaQuery().eq(MedRecord::getVisitId, visitId).one();
    }

    @Override
    public List<MedRecord> getPetTimeline(Long petId) {
        return lambdaQuery()
                .eq(MedRecord::getPetId, petId)
                .orderByDesc(MedRecord::getCreateTime)
                .list();
    }

    @Override
    public IPage<MedRecord> getRecordPage(int pageNum, int pageSize, Long doctorId, Long ownerId) {
        Page<MedRecord> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<MedRecord> query = new LambdaQueryWrapper<>();
        if (doctorId != null) {
            query.eq(MedRecord::getDoctorId, doctorId);
        }
        if (ownerId != null) {
            List<Long> ownerPetIds = petInfoMapper.selectList(
                    new LambdaQueryWrapper<PetInfo>().eq(PetInfo::getOwnerId, ownerId)
            ).stream().map(PetInfo::getId).toList();
            if (ownerPetIds.isEmpty()) {
                return page;
            }
            query.in(MedRecord::getPetId, ownerPetIds);
        }
        query.orderByDesc(MedRecord::getId);
        IPage<MedRecord> result = page(page, query);
        enrichRecords(result.getRecords(), false);
        return result;
    }

    private void enrichRecords(List<MedRecord> records, boolean includeOrders) {
        if (records == null || records.isEmpty()) return;

        Set<Long> petIds = records.stream().map(MedRecord::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> doctorIds = records.stream().map(MedRecord::getDoctorId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> visitIds = records.stream().map(MedRecord::getVisitId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, PetInfo> petMap = petIds.isEmpty() ? Collections.emptyMap() :
                petInfoMapper.selectBatchIds(petIds).stream().collect(Collectors.toMap(PetInfo::getId, Function.identity(), (a, b) -> a));
        Map<Long, ClinicDoctor> docMap = doctorIds.isEmpty() ? Collections.emptyMap() :
                clinicDoctorMapper.selectBatchIds(doctorIds).stream().collect(Collectors.toMap(ClinicDoctor::getId, Function.identity(), (a, b) -> a));
        Map<Long, ClinicVisit> visitMap = visitIds.isEmpty() ? Collections.emptyMap() :
                clinicVisitMapper.selectBatchIds(visitIds).stream().collect(Collectors.toMap(ClinicVisit::getId, Function.identity(), (a, b) -> a));

        Set<Long> deptIds = new java.util.HashSet<>();
        docMap.values().stream().map(ClinicDoctor::getDeptId).filter(Objects::nonNull).forEach(deptIds::add);
        visitMap.values().stream().map(ClinicVisit::getDeptId).filter(Objects::nonNull).forEach(deptIds::add);
        Map<Long, ClinicDept> deptMap = deptIds.isEmpty() ? Collections.emptyMap() :
                clinicDeptMapper.selectBatchIds(deptIds).stream().collect(Collectors.toMap(ClinicDept::getId, Function.identity(), (a, b) -> a));

        Set<Long> userIds = docMap.values().stream().map(ClinicDoctor::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, SysUser> userMap = userIds.isEmpty() ? Collections.emptyMap() :
                sysUserMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));

        for (MedRecord record : records) {
            if (record == null) continue;
            record.setRecordNo("MR" + record.getId());
            PetInfo pet = petMap.get(record.getPetId());
            if (pet != null) {
                record.setPetName(pet.getName());
                record.setPetSpecies(pet.getSpecies());
                record.setPetBreed(pet.getBreed());
            }
            ClinicDoctor doc = docMap.get(record.getDoctorId());
            if (doc != null) {
                record.setDoctorTitle(doc.getTitle());
                SysUser u = userMap.get(doc.getUserId());
                if (u != null) {
                    record.setDoctorName(u.getRealName());
                }
            }
            ClinicVisit visit = visitMap.get(record.getVisitId());
            if (visit != null) {
                record.setRevisitDate(visit.getFollowUpDate());
                Long dId = visit.getDeptId() != null ? visit.getDeptId() : (doc != null ? doc.getDeptId() : null);
                if (dId != null && deptMap.containsKey(dId)) {
                    record.setDeptName(deptMap.get(dId).getDeptName());
                }
            }
            if (includeOrders && record.getVisitId() != null) {
                List<MedPrescription> prescs = medPrescriptionMapper.selectList(
                        new LambdaQueryWrapper<MedPrescription>().eq(MedPrescription::getVisitId, record.getVisitId()));
                if (prescs != null && !prescs.isEmpty()) {
                    String st = prescs.get(0).getStatus();
                    record.setPrescStatus(st != null ? st.toUpperCase() : "PAID");
                    List<Long> prescIds = prescs.stream().map(MedPrescription::getId).filter(Objects::nonNull).toList();
                    if (!prescIds.isEmpty()) {
                        record.setPrescriptionItems(medPrescItemMapper.selectList(
                                new LambdaQueryWrapper<MedPrescItem>().in(MedPrescItem::getPrescId, prescIds)));
                    }
                }
                List<MedExamOrder> exams = medExamOrderMapper.selectList(
                        new LambdaQueryWrapper<MedExamOrder>()
                                .eq(MedExamOrder::getVisitId, record.getVisitId())
                                .orderByDesc(MedExamOrder::getId));
                record.setExamOrders(exams);
            }
        }
    }
}
