package com.hospital.registration.app.controller;

import com.hospital.registration.app.application.VisitCompletionApplicationService;
import com.hospital.registration.app.application.dto.CompleteVisitCommand;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 就诊记录保存接口。
 */
@Tag(name = "就诊记录", description = "就诊记录保存")
@RestController
@RequestMapping("/api/visit")
@RequiredArgsConstructor
public class VisitCompletionController {

    private final VisitCompletionApplicationService visitCompletionApplicationService;

    /**
     * 保存就诊记录并完成挂号单。
     *
     * @param command 完成就诊命令
     * @return 操作结果
     */
    @Operation(summary = "就诊登记并完成（医生）")
    @AuditLog(module = "接诊", action = "就诊记录保存")
    @PostMapping("/complete")
    public Result<Void> complete(@Valid @RequestBody CompleteVisitCommand command) {
        visitCompletionApplicationService.complete(command);
        return Result.success();
    }
}
