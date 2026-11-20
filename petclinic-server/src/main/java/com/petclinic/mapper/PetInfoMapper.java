package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.PetInfo;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PetInfoMapper extends BaseMapper<PetInfo> {
}
