package com.hospital.registration.app.controller;

import com.hospital.registration.app.application.ProfileApplicationService;
import com.hospital.registration.app.application.dto.PasswordUpdateCommand;
import com.hospital.registration.app.application.dto.ProfileUpdateCommand;
import com.hospital.registration.app.application.dto.ProfileView;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前用户个人信息接口。
 */
@Tag(name = "个人信息", description = "个人信息与密码维护")
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileApplicationService profileApplicationService;

    /**
     * 查询当前用户个人信息。
     *
     * @return 个人信息
     */
    @Operation(summary = "查询当前用户个人信息")
    @GetMapping
    public Result<ProfileView> getProfile() {
        return Result.success(profileApplicationService.getProfile());
    }

    /**
     * 修改当前用户个人信息。
     *
     * @param command 修改命令
     * @return 操作结果
     */
    @Operation(summary = "修改当前用户个人信息")
    @AuditLog(module = "个人信息", action = "修改个人信息")
    @PutMapping
    public Result<Void> update(@Valid @RequestBody ProfileUpdateCommand command) {
        profileApplicationService.update(command);
        return Result.success();
    }

    /**
     * 修改当前用户密码。
     *
     * @param command 密码修改命令
     * @return 操作结果
     */
    @Operation(summary = "修改当前用户密码")
    @AuditLog(module = "个人信息", action = "修改密码")
    @PutMapping("/password")
    public Result<Void> updatePassword(@Valid @RequestBody PasswordUpdateCommand command) {
        profileApplicationService.updatePassword(command);
        return Result.success();
    }
}
