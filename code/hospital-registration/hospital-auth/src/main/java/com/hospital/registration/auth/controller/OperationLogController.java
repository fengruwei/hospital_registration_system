package com.hospital.registration.auth.controller;

import com.hospital.registration.auth.application.OperationLogApplicationService;
import com.hospital.registration.auth.domain.model.OperationLog;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 操作日志查询接口。
 */
@Tag(name = "操作日志", description = "管理员操作审计查询")
@RestController
@RequestMapping("/api/admin/operation-logs")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogApplicationService operationLogApplicationService;

    /**
     * 分页查询操作日志。
     *
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param operator 操作人关键字
     * @param module 模块
     * @param success 是否成功
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 分页结果
     */
    @Operation(summary = "分页查询操作日志")
    @GetMapping
    public Result<PageResult<OperationLog>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String operator,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        return Result.success(operationLogApplicationService.page(
                pageNum, pageSize, operator, module, success, startTime, endTime));
    }
}
