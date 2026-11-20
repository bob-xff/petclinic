package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.PetVaccineRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PetVaccineRecordMapper extends BaseMapper<PetVaccineRecord> {
}
