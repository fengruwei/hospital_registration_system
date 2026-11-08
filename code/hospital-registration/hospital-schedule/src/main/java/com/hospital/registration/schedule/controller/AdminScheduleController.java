package com.hospital.registration.schedule.controller;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.schedule.application.ScheduleAdminApplicationService;
import com.hospital.registration.schedule.domain.model.ScheduleAdminView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 管理员排班查询接口。
 */
@Tag(name = "管理员排班", description = "全量排班查询")
@RestController
@RequestMapping("/api/admin/schedules")
@RequiredArgsConstructor
public class AdminScheduleController {

    private final ScheduleAdminApplicationService scheduleAdminApplicationService;

    @Operation(summary = "分页查询全部排班（管理员）")
    @GetMapping
    public Result<PageResult<ScheduleAdminView>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate workDate,
            @RequestParam(required = false) Integer status) {
        return Result.success(scheduleAdminApplicationService.page(
                pageNum, pageSize, deptId, workDate, status));
    }
}
