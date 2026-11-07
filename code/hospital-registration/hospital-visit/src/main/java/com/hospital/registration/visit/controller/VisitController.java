package com.hospital.registration.visit.controller;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.visit.application.VisitApplicationService;
import com.hospital.registration.visit.application.dto.RecordVisitCommand;
import com.hospital.registration.visit.domain.entity.VisitRecord;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 就诊记录接口（接入层）。
 */
@Tag(name = "就诊记录", description = "就诊登记/记录查询")
@RestController
@RequestMapping("/api/visit")
@RequiredArgsConstructor
public class VisitController {

    private final VisitApplicationService visitApplicationService;

    @Operation(summary = "就诊结果登记（医生）")
    @PostMapping("/record")
    public Result<Void> record(@Valid @RequestBody RecordVisitCommand command) {
        visitApplicationService.record(command);
        return Result.success();
    }

    @Operation(summary = "分页查询就诊记录")
    @GetMapping("/page")
    public Result<PageResult<VisitRecord>> page(@RequestParam(defaultValue = "1") long pageNum,
                                                @RequestParam(defaultValue = "10") long pageSize,
                                                @RequestParam(required = false) Long patientId,
                                                @RequestParam(required = false) Long doctorId) {
        return Result.success(visitApplicationService.page(pageNum, pageSize, patientId, doctorId));
    }
}
