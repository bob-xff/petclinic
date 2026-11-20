package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.ClinicSchedule;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ClinicScheduleMapper extends BaseMapper<ClinicSchedule> {
}
