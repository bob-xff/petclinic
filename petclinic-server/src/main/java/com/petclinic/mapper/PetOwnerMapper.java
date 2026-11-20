package com.petclinic.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.entity.PetOwner;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PetOwnerMapper extends BaseMapper<PetOwner> {
}
