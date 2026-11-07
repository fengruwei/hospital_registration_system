package com.hospital.registration.message.controller;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.message.application.MessageApplicationService;
import com.hospital.registration.message.domain.entity.Message;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内消息接口（接入层）。
 */
@Tag(name = "消息", description = "消息列表/已读")
@RestController
@RequestMapping("/api/message")
@RequiredArgsConstructor
public class MessageController {

    private final MessageApplicationService messageApplicationService;

    @Operation(summary = "分页查询我的消息")
    @GetMapping("/page")
    public Result<PageResult<Message>> page(@RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "10") long pageSize,
                                            @RequestParam(required = false) Integer readFlag) {
        return Result.success(messageApplicationService.page(pageNum, pageSize, readFlag));
    }

    @Operation(summary = "标记消息已读")
    @PostMapping("/read/{id}")
    public Result<Void> markRead(@PathVariable Long id) {
        messageApplicationService.markRead(id);
        return Result.success();
    }
}
