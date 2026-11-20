package com.petclinic.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.entity.ClinicDept;
import com.petclinic.mapper.ClinicDeptMapper;
import com.petclinic.service.DeptService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 门诊科室与诊室服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeptServiceImpl extends ServiceImpl<ClinicDeptMapper, ClinicDept> implements DeptService {

    @Override
    public List<ClinicDept> getActiveDepts() {
        return lambdaQuery()
                .eq(ClinicDept::getStatus, 1)
                .orderByAsc(ClinicDept::getId)
                .list();
    }
}
