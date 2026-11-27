package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.AppointmentCreateRequest;
import com.petclinic.entity.ClinicAppointment;
import com.petclinic.entity.ClinicQueueTicket;

import java.util.List;

/**
 * 门诊预约挂号服务接口
 */
public interface AppointmentService extends IService<ClinicAppointment> {

    ClinicAppointment createAppointment(AppointmentCreateRequest request);

    boolean cancelAppointment(Long appointmentId, String cancelReason);

    ClinicQueueTicket checkIn(Long appointmentId);

    IPage<ClinicAppointment> getMyAppointments(Long ownerId, int pageNum, int pageSize);

    void enrichDetails(ClinicAppointment appointment);

    void enrichDetailsBatch(List<ClinicAppointment> appointments);
}
