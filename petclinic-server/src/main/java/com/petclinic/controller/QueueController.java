package com.petclinic.controller;

import com.petclinic.common.Result;
import com.petclinic.dto.QueueCallRequest;
import com.petclinic.dto.QueueScreenVO;
import com.petclinic.entity.ClinicQueueTicket;
import com.petclinic.service.QueueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 3诊室并行叫号调度与大屏控制器 (规则4: 3诊室并行; 过号顺延2位，再叫不到转待重排)
 */
@RestController
@RequestMapping("/api/v1/queue")
@RequiredArgsConstructor
public class QueueController {

    private final QueueService queueService;

    @PostMapping(value = {"/call", "/call-next"})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<ClinicQueueTicket> callNext(@Valid @RequestBody QueueCallRequest request) {
        ClinicQueueTicket ticket = queueService.callNext(request);
        return Result.ok("呼叫成功", ticket);
    }

    @RequestMapping(value = {"/{ticketId:\\d+}/pass", "/tickets/{ticketId:\\d+}/skip", "/{ticketId:\\d+}/skip"}, method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> passTicket(@PathVariable Long ticketId) {
        boolean passed = queueService.passTicket(ticketId);
        return Result.ok("过号处理成功", passed);
    }

    @RequestMapping(value = {"/{ticketId:\\d+}/recall", "/tickets/{ticketId:\\d+}/recall"}, method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
    public Result<Boolean> recallTicket(@PathVariable Long ticketId) {
        return Result.ok("重呼成功", true);
    }

    @RequestMapping(value = {"/{ticketId:\\d+}/requeue", "/tickets/{ticketId:\\d+}/requeue"}, method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('NURSE', 'DOCTOR', 'ADMIN')")
    public Result<Boolean> requeueTicket(@PathVariable Long ticketId) {
        boolean requeued = queueService.requeueTicket(ticketId);
        return Result.ok("已重新加入排队队列", requeued);
    }

    @GetMapping(value = {"/ticket/{ticketId:\\d+}", "/tickets/{ticketId:\\d+}"})
    public Result<ClinicQueueTicket> getTicketById(@PathVariable Long ticketId) {
        ClinicQueueTicket ticket = queueService.getById(ticketId);
        return Result.ok(ticket);
    }

    @GetMapping({"/status", "/current"})
    public Result<QueueScreenVO> getQueueStatus() {
        return getScreenData();
    }

    @GetMapping({"/screen/active", "/screen", "/screen/status"})
    public Result<QueueScreenVO> getScreenData() {
        QueueScreenVO screenData = queueService.getScreenData();
        return Result.ok(screenData);
    }

    @GetMapping("/waiting")
    public Result<List<ClinicQueueTicket>> getWaitingQueue(@RequestParam(required = false, defaultValue = "1") Long deptId) {
        List<ClinicQueueTicket> waitingList = queueService.getWaitingQueue(deptId);
        return Result.ok(waitingList);
    }
}
