package com.hospital.registration.registration.controller;

import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.registration.application.dto.PaymentCallbackCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 支付回调接口。
 */
@Tag(name = "支付", description = "支付结果回调")
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final RegistrationApplicationService registrationApplicationService;

    @Operation(summary = "模拟支付结果回调")
    @AuditLog(module = "支付", action = "支付结果回调")
    @PostMapping("/callback")
    public Result<Void> callback(@Valid @RequestBody PaymentCallbackCommand command) {
        registrationApplicationService.paymentCallback(
                command.getOutTradeNo(), command.getResult());
        return Result.success();
    }
}
