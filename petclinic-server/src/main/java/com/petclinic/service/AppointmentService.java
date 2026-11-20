package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.AppointmentCreateRequest;
import com.petclinic.entity.ClinicAppointment;
import com.petclinic.entity.ClinicQueueTicket;

/**
 * 门诊预约挂号服务接口
 */
public interface AppointmentService extends IService<ClinicAppointment> {

    /**
     * 创建预约挂号 (规则1: 占用号源slot; 规则2: 校验爽约黑名单)
     */
    ClinicAppointment createAppointment(AppointmentCreateRequest request);

    /**
     * 取消预约 (规则2: 提前 2 小时可取消，释放号源)
     */
    boolean cancelAppointment(Long appointmentId, String cancelReason);

    /**
     * 前台或自主签到 (规则3: 预约前30分钟开放签到，生成排队号票入队，超时15分钟转普通队列)
     */
    ClinicQueueTicket checkIn(Long appointmentId);

    /**
     * 查询我的预约列表 (宠物主/前台)
     */
    IPage<ClinicAppointment> getMyAppointments(Long ownerId, int pageNum, int pageSize);

    /**
     * 填充预约展示扩展信息 (宠物名、宠主名、医生名、科室名、排队票号等)
     */
    void enrichDetails(ClinicAppointment appointment);
}
