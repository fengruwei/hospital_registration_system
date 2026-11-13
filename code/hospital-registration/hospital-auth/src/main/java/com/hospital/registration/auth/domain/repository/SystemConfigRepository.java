package com.hospital.registration.auth.domain.repository;

import com.hospital.registration.auth.domain.model.SystemConfig;
import com.hospital.registration.common.api.PageResult;

import java.util.Optional;

/**
 * 系统参数仓储接口。
 */
public interface SystemConfigRepository {

    /**
     * 分页查询系统参数。
     *
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param keyword 参数名称或键关键字
     * @return 参数分页结果
     */
    PageResult<SystemConfig> page(long pageNum, long pageSize, String keyword);

    /**
     * 按参数键查询。
     *
     * @param configKey 参数键
     * @return 系统参数
     */
    Optional<SystemConfig> findByKey(String configKey);

    /**
     * 更新参数值。
     *
     * @param configKey 参数键
     * @param configValue 参数值
     * @return 受影响行数
     */
    int updateValue(String configKey, String configValue);
}
