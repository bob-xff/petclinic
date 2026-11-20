package com.petclinic.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.entity.ClinicDoctor;
import com.petclinic.entity.SysUser;
import com.petclinic.mapper.ClinicDoctorMapper;
import com.petclinic.mapper.SysUserMapper;
import com.petclinic.service.DoctorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 门诊兽医服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DoctorServiceImpl extends ServiceImpl<ClinicDoctorMapper, ClinicDoctor> implements DoctorService {

    private final SysUserMapper sysUserMapper;

    @Override
    public List<ClinicDoctor> getByDeptId(Long deptId) {
        List<ClinicDoctor> doctors = lambdaQuery()
                .eq(ClinicDoctor::getDeptId, deptId)
                .eq(ClinicDoctor::getStatus, 1)
                .list();

        for (ClinicDoctor doctor : doctors) {
            populateUserInfo(doctor);
        }
        return doctors;
    }

    @Override
    public IPage<ClinicDoctor> getDoctorPage(int pageNum, int pageSize, String keyword) {
        Page<ClinicDoctor> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ClinicDoctor> query = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(keyword)) {
            query.and(w -> w.like(ClinicDoctor::getTitle, keyword)
                    .or().like(ClinicDoctor::getSpecialty, keyword));
        }
        query.orderByDesc(ClinicDoctor::getId);
        IPage<ClinicDoctor> resultPage = page(page, query);
        for (ClinicDoctor doctor : resultPage.getRecords()) {
            populateUserInfo(doctor);
        }
        return resultPage;
    }

    private void populateUserInfo(ClinicDoctor doctor) {
        if (doctor != null && doctor.getUserId() != null) {
            SysUser user = sysUserMapper.selectById(doctor.getUserId());
            if (user != null) {
                doctor.setDoctorName(user.getRealName());
                doctor.setAvatar(user.getAvatar());
            }
        }
    }
}
