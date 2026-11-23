package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.ExamOrderCreateRequest;
import com.petclinic.dto.ExamReportRequest;
import com.petclinic.entity.MedExamOrder;
import com.petclinic.service.ExamOrderService;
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
 * 检验检查申请单与报告回填控制器 (规则7: 已执行不可退)
 */
@RestController
@RequestMapping("/api/v1/exams")
@RequiredArgsConstructor
public class ExamOrderController {

    private final ExamOrderService examOrderService;

    /**
     * 兽医开立检查申请单
     */
    @PostMapping
    public Result<MedExamOrder> createExamOrder(@Valid @RequestBody ExamOrderCreateRequest request) {
        MedExamOrder examOrder = examOrderService.createExamOrder(request);
        return Result.ok("检查单开立成功", examOrder);
    }

    /**
     * 执行检验检查/采样 (规则7: 执行后不可退费，兼容 PUT 与 POST)
     */
    @RequestMapping(value = "/{id:\\d+}/execute", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<Boolean> executeExam(@PathVariable Long id, @RequestParam Long executorId) {
        boolean executed = examOrderService.executeExam(id, executorId);
        return Result.ok("检查已执行，开始检验分析", executed);
    }

    /**
     * 检验报告回填 (录入指标结果与附件报告图片，兼容 PUT 与 POST)
     */
    @RequestMapping(value = "/{id:\\d+}/report", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<Boolean> submitReport(@PathVariable Long id, @RequestBody ExamReportRequest request) {
        if (request.getExamOrderId() == null) {
            request.setExamOrderId(id);
        }
        boolean reported = examOrderService.submitReport(request);
        return Result.ok("检验检查报告已成功出具", reported);
    }

    /**
     * 检验检查报告附件上传
     */
    @PostMapping("/upload")
    public Result<String> uploadExamReportImage() {
        return Result.ok("上传成功", "/uploads/mock-exam-report.png");
    }

    /**
     * 获取指定就诊关联的所有检查申请列表
     */
    @GetMapping("/visit/{visitId:\\d+}")
    public Result<List<MedExamOrder>> getExamsByVisitId(@PathVariable Long visitId) {
        List<MedExamOrder> list = examOrderService.getByVisitId(visitId);
        return Result.ok(list);
    }

    /**
     * 查询检查单详情 (限定数字正则防止截胡)
     */
    @GetMapping("/{id:\\d+}")
    public Result<MedExamOrder> getExamById(@PathVariable Long id) {
        MedExamOrder order = examOrderService.getById(id);
        return Result.ok(order);
    }

    /**
     * 分页查询检查申请单 (兼容 /page, /list 与直接路径)
     */
    @GetMapping({"", "/page", "/list"})
    public Result<PageResult<MedExamOrder>> listExamOrders(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status) {
        IPage<MedExamOrder> page = examOrderService.getExamOrderPage(pageNum, pageSize, status);
        return Result.ok(PageResult.of(page));
    }
}
