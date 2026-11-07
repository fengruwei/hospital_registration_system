package com.hospital.registration.schedule.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.infrastructure.mapper.DeptMapper;
import com.hospital.registration.schedule.infrastructure.mapper.DoctorMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 基础数据接口（接入层）：科室、医生查询。
 */
@Tag(name = "基础数据", description = "科室/医生查询")
@RestController
@RequestMapping("/api/master")
@RequiredArgsConstructor
public class MasterDataController {

    private final DeptMapper deptMapper;
    private final DoctorMapper doctorMapper;

    @Operation(summary = "查询启用中的科室列表")
    @GetMapping("/depts")
    public Result<List<Dept>> listDepts() {
        return Result.success(deptMapper.selectList(
                new LambdaQueryWrapper<Dept>().eq(Dept::getStatus, 1)));
    }

    @Operation(summary = "查询某科室的医生列表")
    @GetMapping("/doctors")
    public Result<List<Doctor>> listDoctors(@RequestParam(required = false) Long deptId) {
        return Result.success(doctorMapper.selectWithRealName(deptId));
    }
}
