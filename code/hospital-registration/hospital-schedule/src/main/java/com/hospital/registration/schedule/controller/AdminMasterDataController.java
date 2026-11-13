package com.hospital.registration.schedule.controller;

import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import com.hospital.registration.schedule.application.DeptAdminApplicationService;
import com.hospital.registration.schedule.application.DoctorAdminApplicationService;
import com.hospital.registration.schedule.application.dto.DeptCommand;
import com.hospital.registration.schedule.application.dto.DoctorCreateCommand;
import com.hospital.registration.schedule.application.dto.DoctorUpdateCommand;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.model.DoctorAdminView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理员基础数据维护接口：科室、医生。
 */
@Tag(name = "管理员基础数据", description = "科室/医生维护")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminMasterDataController {

    private final DeptAdminApplicationService deptAdminApplicationService;
    private final DoctorAdminApplicationService doctorAdminApplicationService;

    @Operation(summary = "查询全部科室（管理员）")
    @GetMapping("/depts")
    public Result<List<Dept>> listDepts(@RequestParam(required = false) String keyword) {
        return Result.success(deptAdminApplicationService.list(keyword));
    }

    @Operation(summary = "新增科室（管理员）")
    @AuditLog(module = "科室管理", action = "新增科室")
    @PostMapping("/depts")
    public Result<Long> createDept(@Valid @RequestBody DeptCommand command) {
        return Result.success(deptAdminApplicationService.create(command));
    }

    @Operation(summary = "修改科室（管理员）")
    @AuditLog(module = "科室管理", action = "修改科室")
    @PutMapping("/depts/{id}")
    public Result<Void> updateDept(@PathVariable Long id, @Valid @RequestBody DeptCommand command) {
        deptAdminApplicationService.update(id, command);
        return Result.success();
    }

    @Operation(summary = "停用科室（管理员）")
    @AuditLog(module = "科室管理", action = "停用科室")
    @DeleteMapping("/depts/{id}")
    public Result<Void> disableDept(@PathVariable Long id) {
        deptAdminApplicationService.disable(id);
        return Result.success();
    }

    @Operation(summary = "查询全部医生（管理员）")
    @GetMapping("/doctors")
    public Result<List<DoctorAdminView>> listDoctors(@RequestParam(required = false) Long deptId,
                                                     @RequestParam(required = false) String keyword) {
        return Result.success(doctorAdminApplicationService.list(deptId, keyword));
    }

    @Operation(summary = "新增医生（管理员）")
    @AuditLog(module = "医生管理", action = "新增医生")
    @PostMapping("/doctors")
    public Result<Long> createDoctor(@Valid @RequestBody DoctorCreateCommand command) {
        return Result.success(doctorAdminApplicationService.create(command));
    }

    @Operation(summary = "修改医生（管理员）")
    @AuditLog(module = "医生管理", action = "修改医生")
    @PutMapping("/doctors/{id}")
    public Result<Void> updateDoctor(@PathVariable Long id, @Valid @RequestBody DoctorUpdateCommand command) {
        doctorAdminApplicationService.update(id, command);
        return Result.success();
    }

    @Operation(summary = "停用医生（管理员）")
    @AuditLog(module = "医生管理", action = "停用医生")
    @DeleteMapping("/doctors/{id}")
    public Result<Void> disableDoctor(@PathVariable Long id) {
        doctorAdminApplicationService.disable(id);
        return Result.success();
    }
}
