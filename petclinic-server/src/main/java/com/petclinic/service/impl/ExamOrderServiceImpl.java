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
import com.petclinic.dto.ExamOrderCreateRequest;
import com.petclinic.dto.ExamReportRequest;
import com.petclinic.entity.MedExamOrder;
import com.petclinic.mapper.MedExamOrderMapper;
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
import java.util.List;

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

        // 项目名称与分类映射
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

        // 联动更新/汇总就诊收费单 (先诊后付 规则7)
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

        // 规则7: 只有支付成功的检验单才允许进入采检执行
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

        examOrder.setResultSummary(request.getResultSummary());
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
        return lambdaQuery()
                .eq(MedExamOrder::getVisitId, visitId)
                .orderByDesc(MedExamOrder::getId)
                .list();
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
            resultPage.getRecords().forEach(this::enrichExamDetails);
        }
        return resultPage;
    }

    private void enrichExamDetails(MedExamOrder exam) {
        if (exam == null) return;
        exam.setOrderNumber(exam.getOrderNo());
        exam.setItemName(exam.getExamName());
        if (exam.getVisitId() != null) {
            ClinicVisit visit = clinicVisitMapper.selectById(exam.getVisitId());
            if (visit != null) {
                if (visit.getPetId() != null) {
                    PetInfo pet = petInfoMapper.selectById(visit.getPetId());
                    if (pet != null) {
                        exam.setPetName(pet.getName());
                        exam.setSpecies(pet.getSpecies());
                        exam.setBreed(pet.getBreed());
                    }
                }
                if (visit.getOwnerId() != null) {
                    PetOwner owner = petOwnerMapper.selectById(visit.getOwnerId());
                    if (owner != null && owner.getUserId() != null) {
                        SysUser u = sysUserMapper.selectById(owner.getUserId());
                        if (u != null) {
                            exam.setOwnerName(u.getRealName());
                        }
                    }
                }
                if (visit.getDoctorId() != null) {
                    ClinicDoctor doc = clinicDoctorMapper.selectById(visit.getDoctorId());
                    if (doc != null && doc.getUserId() != null) {
                        SysUser u = sysUserMapper.selectById(doc.getUserId());
                        if (u != null) {
                            exam.setDoctorName(u.getRealName());
                        }
                    }
                }
            }
        }
    }
}
