package com.hospital.registration.auth.controller;

import com.hospital.registration.auth.application.AuthApplicationService;
import com.hospital.registration.auth.application.dto.LoginCommand;
import com.hospital.registration.auth.application.dto.LoginResult;
import com.hospital.registration.auth.application.dto.RegisterCommand;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.util.BizUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（接入层）：登录、注册、当前用户信息。
 */
@Tag(name = "认证", description = "登录/注册/当前用户")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthApplicationService authApplicationService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<LoginResult> login(@Valid @RequestBody LoginCommand command) {
        return Result.success(authApplicationService.login(command));
    }

    @Operation(summary = "患者注册")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterCommand command) {
        authApplicationService.register(command);
        return Result.success();
    }

    @Operation(summary = "当前登录用户信息")
    @GetMapping("/me")
    public Result<User> me() {
        Long userId = currentUserProvider.currentUserId();
        if (userId == null) {
            return Result.failure(401, "未登录");
        }
        User user = authApplicationService.getById(userId);
        // 敏感字段脱敏
        user.setPhone(BizUtils.maskPhone(user.getPhone()));
        user.setIdCard(BizUtils.maskIdCard(user.getIdCard()));
        user.setPhoneHash(null);
        user.setIdCardHash(null);
        user.setPassword(null);
        return Result.success(user);
    }
}
