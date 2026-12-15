package com.petclinic.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.dto.ExamOrderCreateRequest;
import com.petclinic.dto.ExamReportRequest;
import com.petclinic.entity.*;
import com.petclinic.mapper.*;
import com.petclinic.service.BillService;
import com.petclinic.service.ExamOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 检验检查申请单服务实现 (先诊后付与检验执行流转)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExamOrderServiceImpl extends ServiceImpl<MedExamOrderMapper, MedExamOrder> implements ExamOrderService {

    @Lazy
    private final BillService billService;
    private final ClinicVisitMapper clinicVisitMapper;
    private final PetInfoMapper petInfoMapper;
    private final PetOwnerMapper petOwnerMapper;
    private final SysUserMapper sysUserMapper;
    private final ClinicDoctorMapper clinicDoctorMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MedExamOrder createExamOrder(ExamOrderCreateRequest request) {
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

        String finalExamName = request.getExamName();
        if (StrUtil.isBlank(finalExamName)) {
            if (request.getExamItemIds() != null && !request.getExamItemIds().isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (Long id : request.getExamItemIds()) {
                    if (sb.length() > 0) sb.append(" + ");
                    if (id == 1L) sb.append("血常规五分类");
                    else if (id == 2L) sb.append("生化基础10项");
                    else if (id == 3L) sb.append("腹部B超探查");
                    else if (id == 4L) sb.append("全身体格DR拍摄");
                    else if (id == 5L) sb.append("犬细小抗原快检");
                    else if (id == 6L) sb.append("猫瘟抗原快检");
                    else sb.append("检验项目#").append(id);
                }
                finalExamName = sb.toString();
            } else {
                finalExamName = "门诊实验室综合检验";
            }
        }

        Long finalDictId = request.getExamTypeDictId() != null ? request.getExamTypeDictId() : 1L;
        String examNo = "EXM" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")) + RandomUtil.randomNumbers(4);

        MedExamOrder examOrder = MedExamOrder.builder()
                .orderNo(examNo)
                .visitId(request.getVisitId())
                .doctorId(request.getDoctorId())
                .examTypeDictId(finalDictId)
                .examName(finalExamName)
                .status(StatusConstant.ExamOrder.PENDING_PAYMENT)
                .resultSummary("")
                .resultDetail(StrUtil.isNotBlank(request.getNotes()) ? "临床关注：" + request.getNotes() : "")
                .reportImageUrls("")
                .build();
        save(examOrder);

        try {
            billService.generateBill(request.getVisitId());
        } catch (Exception e) {
            log.warn("自动汇总化验收费单暂缓: {}", e.getMessage());
        }

        log.info("开立化验检查申请单成功: [{}], 项目: [{}]", examNo, finalExamName);
        return examOrder;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean executeExam(Long examOrderId, Long executorId) {
        MedExamOrder examOrder = getById(examOrderId);
        if (examOrder == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "检验单不存在");
        }
        if (!StatusConstant.ExamOrder.PAID.equals(examOrder.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "检验项目尚未缴费，禁止执行采检！");
        }

        examOrder.setStatus(StatusConstant.ExamOrder.EXECUTED);
        examOrder.setExecuteTime(LocalDateTime.now());
        updateById(examOrder);

        log.info("检验单 [{}] 已进入采检执行状态 (规则7: 已执行项目不可退费)", examOrder.getOrderNo());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean submitReport(ExamReportRequest request) {
        MedExamOrder examOrder = getById(request.getExamOrderId());
        if (examOrder == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "检验单不存在");
        }

        String summary = request.resolveResultSummary();
        if (StrUtil.isBlank(summary)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "检验结论或指标总结不能为空");
        }
        examOrder.setResultSummary(summary);
        if (request.getIndicators() != null && !request.getIndicators().isEmpty()) {
            examOrder.setResultDetail(cn.hutool.json.JSONUtil.toJsonStr(request.getIndicators()));
        }
        if (StrUtil.isNotBlank(request.getReportImageUrls())) {
            examOrder.setReportImageUrls(request.getReportImageUrls());
        }
        examOrder.setStatus(StatusConstant.ExamOrder.REPORTED);
        examOrder.setReportTime(LocalDateTime.now());
        updateById(examOrder);

        log.info("检验单 [{}] 报告出具回填完成", examOrder.getOrderNo());
        return true;
    }

    @Override
    public List<MedExamOrder> getByVisitId(Long visitId) {
        List<MedExamOrder> list = lambdaQuery()
                .eq(MedExamOrder::getVisitId, visitId)
                .orderByDesc(MedExamOrder::getId)
                .list();
        enrichExamDetailsBatch(list);
        return list;
    }

    @Override
    public List<MedExamOrder> getMyExamOrders(Long ownerId, Long petId) {
        if (ownerId == null) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<ClinicVisit> visitQuery = new LambdaQueryWrapper<ClinicVisit>()
                .eq(ClinicVisit::getOwnerId, ownerId);
        if (petId != null) {
            visitQuery.eq(ClinicVisit::getPetId, petId);
        }
        List<ClinicVisit> visits = clinicVisitMapper.selectList(visitQuery);
        if (visits == null || visits.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> visitIds = visits.stream()
                .map(ClinicVisit::getId)
                .filter(Objects::nonNull)
                .toList();
        if (visitIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<MedExamOrder> list = lambdaQuery()
                .in(MedExamOrder::getVisitId, visitIds)
                .orderByDesc(MedExamOrder::getId)
                .list();
        enrichExamDetailsBatch(list);
        return list;
    }

    @Override
    public IPage<MedExamOrder> getExamOrderPage(int pageNum, int pageSize, String status) {
        Page<MedExamOrder> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<MedExamOrder> query = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(status)) {
            query.eq(MedExamOrder::getStatus, status);
        }
        query.orderByDesc(MedExamOrder::getId);
        IPage<MedExamOrder> resultPage = page(page, query);
        if (resultPage.getRecords() != null) {
            enrichExamDetailsBatch(resultPage.getRecords());
        }
        return resultPage;
    }

    private void enrichExamDetailsBatch(List<MedExamOrder> exams) {
        if (exams == null || exams.isEmpty()) return;

        Set<Long> visitIds = exams.stream().map(MedExamOrder::getVisitId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ClinicVisit> visitMap = visitIds.isEmpty() ? Collections.emptyMap() :
                clinicVisitMapper.selectBatchIds(visitIds).stream().collect(Collectors.toMap(ClinicVisit::getId, Function.identity(), (a, b) -> a));

        Set<Long> petIds = visitMap.values().stream().map(ClinicVisit::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> ownerIds = visitMap.values().stream().map(ClinicVisit::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet());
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

        for (MedExamOrder exam : exams) {
            if (exam == null) continue;
            exam.setOrderNumber(exam.getOrderNo());
            exam.setItemName(exam.getExamName());
            ClinicVisit visit = visitMap.get(exam.getVisitId());
            if (visit != null) {
                exam.setPetId(visit.getPetId());
                exam.setOwnerId(visit.getOwnerId());
                PetInfo pet = petMap.get(visit.getPetId());
                if (pet != null) {
                    exam.setPetName(pet.getName());
                    exam.setSpecies(pet.getSpecies());
                    exam.setBreed(pet.getBreed());
                }
                PetOwner owner = ownerMap.get(visit.getOwnerId());
                if (owner != null && owner.getUserId() != null) {
                    SysUser u = userMap.get(owner.getUserId());
                    if (u != null) {
                        exam.setOwnerName(u.getRealName());
                    }
                }
                ClinicDoctor doc = doctorMap.get(visit.getDoctorId());
                if (doc != null && doc.getUserId() != null) {
                    SysUser u = userMap.get(doc.getUserId());
                    if (u != null) {
                        exam.setDoctorName(u.getRealName());
                    }
                }
            }
        }
    }
}
