package com.hospital.registration.statistics.controller;

import com.hospital.registration.common.api.Result;
import com.hospital.registration.statistics.application.StatisticsApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

/**
 * 统计看板接口（接入层，C4 复杂度）。
 */
@Tag(name = "统计看板", description = "四维统计")
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsApplicationService statisticsApplicationService;

    @Operation(summary = "统计看板（挂号量/接诊量/爽约率/收入）")
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return Result.success(statisticsApplicationService.dashboard(start, end));
    }
}
