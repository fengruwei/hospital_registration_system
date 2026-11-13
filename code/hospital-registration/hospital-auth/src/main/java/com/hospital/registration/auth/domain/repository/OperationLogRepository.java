package com.hospital.registration.auth.domain.repository;

import com.hospital.registration.auth.domain.model.OperationLog;
import com.hospital.registration.common.api.PageResult;

import java.time.LocalDateTime;

/**
 * 操作日志仓储接口。
 */
public interface OperationLogRepository {

    /**
     * 保存操作日志。
     *
     * @param operationLog 操作日志
     */
    void save(OperationLog operationLog);

    /**
     * 分页查询操作日志。
     *
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param operator 操作人关键字
     * @param module 模块
     * @param success 是否成功
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 分页结果
     */
    PageResult<OperationLog> page(long pageNum, long pageSize, String operator,
                                  String module, Boolean success,
                                  LocalDateTime startTime, LocalDateTime endTime);
}
