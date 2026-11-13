package com.hospital.registration.auth.controller;

import com.hospital.registration.auth.application.SystemConfigApplicationService;
import com.hospital.registration.auth.application.dto.SystemConfigUpdateCommand;
import com.hospital.registration.auth.domain.model.SystemConfig;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统参数管理接口。
 */
@Tag(name = "系统配置", description = "系统参数查询与修改")
@RestController
@RequestMapping("/api/admin/system-configs")
@RequiredArgsConstructor
public class SystemConfigController {

    private final SystemConfigApplicationService systemConfigApplicationService;

    /**
     * 分页查询系统参数。
     *
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param keyword 关键字
     * @return 分页结果
     */
    @Operation(summary = "分页查询系统参数")
    @GetMapping
    public Result<PageResult<SystemConfig>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword) {
        return Result.success(systemConfigApplicationService.page(pageNum, pageSize, keyword));
    }

    /**
     * 修改系统参数。
     *
     * @param configKey 参数键
     * @param command 修改命令
     * @return 操作结果
     */
    @Operation(summary = "修改系统参数")
    @AuditLog(module = "系统配置", action = "修改系统参数")
    @PutMapping("/{configKey}")
    public Result<Void> update(@PathVariable String configKey,
                               @Valid @RequestBody SystemConfigUpdateCommand command) {
        systemConfigApplicationService.update(configKey, command);
        return Result.success();
    }
}
