package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.MedExamOrder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MedExamOrderMapper extends BaseMapper<MedExamOrder> {
}
