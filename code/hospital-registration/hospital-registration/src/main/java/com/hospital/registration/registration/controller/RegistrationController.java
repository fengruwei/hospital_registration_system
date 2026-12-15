package com.hospital.registration.registration.controller;

import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.registration.application.dto.CreateRegistrationCommand;
import com.hospital.registration.registration.domain.entity.Registration;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 挂号接口（接入层）：创建挂号、支付、取消、报到、完成。
 */
@Tag(name = "挂号", description = "挂号创建/支付/取消/报到/完成")
@RestController
@RequestMapping("/api/registration")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationApplicationService registrationApplicationService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "创建挂号（锁定号源）")
    @PostMapping("/create")
    public Result<Registration> create(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateRegistrationCommand command) {
        // 患者只能为自己挂号（行级隔离）
        Long userId = currentUserProvider.currentUserId();
        if (userId == null) {
            throw BizException.of(401, "未登录");
        }
        command.setUserId(userId);
        command.setIdempotencyKey(idempotencyKey);
        return Result.success(registrationApplicationService.create(command));
    }

    @Operation(summary = "模拟支付（按业务订单号，幂等）")
    @PostMapping("/pay")
    public Result<Void> pay(@RequestParam String orderNo) {
        registrationApplicationService.pay(orderNo);
        return Result.success();
    }

    @Operation(summary = "取消挂号")
    @PostMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable Long id) {
        registrationApplicationService.cancel(id);
        return Result.success();
    }

    @Operation(summary = "报到确认")
    @AuditLog(module = "接诊", action = "患者报到")
    @PostMapping("/checkin/{id}")
    public Result<Void> checkIn(@PathVariable Long id) {
        registrationApplicationService.checkIn(id);
        return Result.success();
    }

    @Operation(summary = "按订单号查询挂号单")
    @GetMapping("/order/{orderNo}")
    public Result<Registration> getByOrderNo(@PathVariable String orderNo) {
        return Result.success(registrationApplicationService.getByOrderNo(orderNo));
    }

    @Operation(summary = "分页查询我的挂号单（行级隔离）")
    @GetMapping("/page")
    public Result<com.hospital.registration.common.api.PageResult<Registration>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Integer status) {
        return Result.success(registrationApplicationService.page(pageNum, pageSize, status));
    }
}
