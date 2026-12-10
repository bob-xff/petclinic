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

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
        populateUserInfoBatch(doctors);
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
        populateUserInfoBatch(resultPage.getRecords());
        return resultPage;
    }

    private void populateUserInfoBatch(List<ClinicDoctor> doctors) {
        if (doctors == null || doctors.isEmpty()) {
            return;
        }
        Set<Long> userIds = doctors.stream()
                .map(ClinicDoctor::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return;
        }
        Map<Long, SysUser> userMap = sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));
        for (ClinicDoctor doctor : doctors) {
            if (doctor != null && doctor.getUserId() != null) {
                SysUser user = userMap.get(doctor.getUserId());
                if (user != null) {
                    doctor.setDoctorName(user.getRealName());
                    doctor.setAvatar(user.getAvatar());
                }
            }
        }
    }
}
