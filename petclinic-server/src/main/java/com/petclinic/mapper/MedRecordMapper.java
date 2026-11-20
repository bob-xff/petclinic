package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.MedRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MedRecordMapper extends BaseMapper<MedRecord> {
}
