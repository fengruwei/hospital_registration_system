package com.hospital.registration.auth.controller;

import com.hospital.registration.auth.application.PasswordResetApplicationService;
import com.hospital.registration.auth.application.dto.PasswordResetConfirmCommand;
import com.hospital.registration.auth.application.dto.PasswordResetRequestCommand;
import com.hospital.registration.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 密码重置接口。
 */
@Tag(name = "密码重置", description = "申请验证码和使用验证码重置密码")
@RestController
@RequestMapping("/api/auth/password-reset")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetApplicationService passwordResetApplicationService;

    @Operation(summary = "申请密码重置验证码")
    @PostMapping("/request")
    public Result<Void> request(@Valid @RequestBody PasswordResetRequestCommand command) {
        passwordResetApplicationService.request(command.getUsername());
        return Result.success("如果账号存在，验证码已发送", null);
    }

    @Operation(summary = "使用一次性验证码重置密码")
    @PostMapping("/confirm")
    public Result<Void> confirm(@Valid @RequestBody PasswordResetConfirmCommand command) {
        passwordResetApplicationService.confirm(command);
        return Result.success();
    }
}
