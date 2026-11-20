package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.MedPrescription;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MedPrescriptionMapper extends BaseMapper<MedPrescription> {
}
