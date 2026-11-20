package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.ClinicDoctor;

import java.util.List;

/**
 * 门诊兽医服务接口
 */
public interface DoctorService extends IService<ClinicDoctor> {

    /**
     * 按科室查询医生列表
     */
    List<ClinicDoctor> getByDeptId(Long deptId);

    /**
     * 分页查询医生档案
     */
    IPage<ClinicDoctor> getDoctorPage(int pageNum, int pageSize, String keyword);
}
