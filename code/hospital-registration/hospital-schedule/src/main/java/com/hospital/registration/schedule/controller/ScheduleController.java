package com.hospital.registration.schedule.controller;

import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import com.hospital.registration.schedule.application.ScheduleApplicationService;
import com.hospital.registration.schedule.application.dto.PublishScheduleCommand;
import com.hospital.registration.schedule.application.dto.ScheduleAvailabilityView;
import com.hospital.registration.schedule.application.dto.SourceView;
import com.hospital.registration.schedule.domain.entity.Schedule;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 排班相关接口（接入层）：科室、医生、排班查询与发布。
 */
@Tag(name = "排班", description = "科室/医生/排班/号源")
@RestController
@RequestMapping("/api/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleApplicationService scheduleApplicationService;
    @Operation(summary = "查询排班（按科室+日期）")
    @GetMapping("/list")
    public Result<List<Schedule>> list(@RequestParam Long deptId,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate workDate) {
        return Result.success(scheduleApplicationService.listByDeptAndDate(deptId, workDate));
    }

    @Operation(summary = "查询排班可用号源余量")
    @GetMapping("/{scheduleId}/availability")
    public Result<ScheduleAvailabilityView> availability(@PathVariable Long scheduleId) {
        return Result.success(scheduleApplicationService.availability(scheduleId));
    }

    @Operation(summary = "查询排班可用号源详情")
    @GetMapping("/{scheduleId}/sources")
    public Result<List<SourceView>> sources(@PathVariable Long scheduleId) {
        return Result.success(scheduleApplicationService.availableSources(scheduleId));
    }

    @Operation(summary = "发布排班（管理员）")
    @AuditLog(module = "排班管理", action = "发布排班")
    @PostMapping("/publish")
    public Result<Long> publish(@Valid @RequestBody PublishScheduleCommand command) {
        return Result.success(scheduleApplicationService.publish(command));
    }

}
