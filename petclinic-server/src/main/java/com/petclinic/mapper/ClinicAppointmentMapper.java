package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.ClinicAppointment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ClinicAppointmentMapper extends BaseMapper<ClinicAppointment> {
}
