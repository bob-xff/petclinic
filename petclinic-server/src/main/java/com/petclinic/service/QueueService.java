package com.petclinic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.QueueCallRequest;
import com.petclinic.dto.QueueScreenVO;
import com.petclinic.entity.ClinicQueueTicket;

import java.util.List;

/**
 * 门诊排队叫号调度服务接口 (规则4: 3诊室并行；过号顺延2位，再叫不到转"待重排")
 */
public interface QueueService extends IService<ClinicQueueTicket> {

    /**
     * 医生呼叫下一位 (3诊室并行)
     */
    ClinicQueueTicket callNext(QueueCallRequest request);

    /**
     * 叫号未到处理：过号 (规则4: 顺延2位)
     */
    boolean passTicket(Long ticketId);

    /**
     * 重新激活排队 / 待重排重新激活
     */
    boolean requeueTicket(Long ticketId);

    /**
     * 获取候诊大屏实时数据 (当前叫号、候诊列表，隐私脱敏)
     */
    QueueScreenVO getScreenData();

    /**
     * 获取指定科室当前的待诊排队队列
     */
    List<ClinicQueueTicket> getWaitingQueue(Long deptId);
}
