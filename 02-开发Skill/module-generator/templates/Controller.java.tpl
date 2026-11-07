package com.hospital.{{module}}.controller;

import com.hospital.common.Result;
import com.hospital.{{module}}.application.{{Entity}}ApplicationService;
import com.hospital.{{module}}.controller.dto.{{Entity}}Request;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * {{Entity}} 接入层控制器。
 * 仅负责参数校验与路由转发，业务逻辑全部委托给 {@link {{Entity}}ApplicationService}。
 *
 * @author 架构设计说明书 3.3 节分层约束
 */
@RestController
@RequestMapping("/api/{{entity}}")
@RequiredArgsConstructor
public class {{Entity}}Controller {

    private final {{Entity}}ApplicationService {{entity}}ApplicationService;

    /**
     * 创建 {{Entity}}。
     */
    @PostMapping
    public Result<Long> create(@Valid @RequestBody {{Entity}}Request req) {
        return Result.ok({{entity}}ApplicationService.create(req));
    }

    /**
     * 分页查询 {{Entity}} 列表。
     */
    @GetMapping
    public Result<?> page(@RequestParam(defaultValue = "1") int pageNum,
                          @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok({{entity}}ApplicationService.page(pageNum, pageSize));
    }
}
