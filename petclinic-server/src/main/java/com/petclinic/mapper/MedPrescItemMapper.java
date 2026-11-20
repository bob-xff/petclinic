package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.MedPrescItem;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MedPrescItemMapper extends BaseMapper<MedPrescItem> {
}
