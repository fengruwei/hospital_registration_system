package com.hospital.registration.message.controller;

import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import com.hospital.registration.message.application.MessageCampaignApplicationService;
import com.hospital.registration.message.application.dto.MessageCampaignCommand;
import com.hospital.registration.message.domain.model.MessageCampaign;
import com.hospital.registration.message.domain.model.MessageTargetView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理员公告管理接口。
 */
@Tag(name = "管理员公告", description = "公告草稿、发布、撤回")
@RestController
@RequestMapping("/api/admin/messages")
@RequiredArgsConstructor
public class AdminMessageController {

    private final MessageCampaignApplicationService messageCampaignApplicationService;

    @Operation(summary = "查询全部公告（管理员）")
    @GetMapping
    public Result<List<MessageCampaign>> list() {
        return Result.success(messageCampaignApplicationService.list());
    }

    @Operation(summary = "查询公告目标患者（管理员）")
    @GetMapping("/patients")
    public Result<List<MessageTargetView>> listPatients() {
        return Result.success(messageCampaignApplicationService.listPatients());
    }

    @Operation(summary = "查询可作为公告目标的医生（管理员）")
    @GetMapping("/doctors")
    public Result<List<MessageTargetView>> listDoctors() {
        return Result.success(messageCampaignApplicationService.listDoctors());
    }

    @Operation(summary = "创建公告草稿（管理员）")
    @AuditLog(module = "公告管理", action = "创建公告")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody MessageCampaignCommand command) {
        return Result.success(messageCampaignApplicationService.create(command));
    }

    @Operation(summary = "编辑公告草稿（管理员）")
    @AuditLog(module = "公告管理", action = "修改公告")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody MessageCampaignCommand command) {
        messageCampaignApplicationService.update(id, command);
        return Result.success();
    }

    @Operation(summary = "发布公告（管理员）")
    @AuditLog(module = "公告管理", action = "发布公告")
    @PostMapping("/{id}/publish")
    public Result<Void> publish(@PathVariable Long id) {
        messageCampaignApplicationService.publish(id);
        return Result.success();
    }

    @Operation(summary = "撤回公告（管理员）")
    @AuditLog(module = "公告管理", action = "撤回公告")
    @PostMapping("/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id) {
        messageCampaignApplicationService.withdraw(id);
        return Result.success();
    }
}
