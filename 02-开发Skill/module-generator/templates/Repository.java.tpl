package com.hospital.{{module}}.domain;

/**
 * {{Entity}} 仓储接口。
 * 接口定义在 domain 层（依赖倒置），实现在 infrastructure 层。
 *
 * @author 架构设计说明书 3.3 节分层约束
 */
public interface {{Entity}}Repository {

    void save({{Entity}} entity);

    Object page(int pageNum, int pageSize);
}
