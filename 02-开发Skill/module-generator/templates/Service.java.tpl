package com.hospital.{{module}}.application;

import com.hospital.{{module}}.domain.{{Entity}};
import com.hospital.{{module}}.domain.{{Entity}}Repository;
import com.hospital.{{module}}.controller.dto.{{Entity}}Request;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {{Entity}} 应用层服务。
 * 负责用例编排与事务边界，业务规则委托给领域层。
 *
 * @author 架构设计说明书 3.3 节分层约束
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class {{Entity}}ApplicationService {

    private final {{Entity}}Repository {{entity}}Repository;

    /**
     * 创建 {{Entity}}。
     * 事务边界标注在本层 public 方法上。
     */
    @Transactional(rollbackFor = Exception.class)
    public Long create({{Entity}}Request req) {
        {{Entity}} entity = {{Entity}}.create(req.getField());
        {{entity}}Repository.save(entity);
        log.info("创建{{Entity}}成功，id={}", entity.getId());
        return entity.getId();
    }

    /**
     * 分页查询（必须分页，禁止无条件全表查询）。
     */
    public Object page(int pageNum, int pageSize) {
        return {{entity}}Repository.page(pageNum, pageSize);
    }
}
