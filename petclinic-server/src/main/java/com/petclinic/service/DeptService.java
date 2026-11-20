package com.petclinic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.ClinicDept;

import java.util.List;

/**
 * 门诊科室与诊室服务接口
 */
public interface DeptService extends IService<ClinicDept> {

    /**
     * 获取所有启用科室列表
     */
    List<ClinicDept> getActiveDepts();
}
