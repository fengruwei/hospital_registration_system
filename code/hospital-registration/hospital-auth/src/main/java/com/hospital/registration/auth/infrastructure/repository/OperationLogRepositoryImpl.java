package com.hospital.registration.auth.infrastructure.repository;

import com.hospital.registration.auth.domain.model.OperationLog;
import com.hospital.registration.auth.domain.repository.OperationLogRepository;
import com.hospital.registration.auth.infrastructure.mapper.OperationLogMapper;
import com.hospital.registration.common.api.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class OperationLogRepositoryImpl implements OperationLogRepository {

    private final OperationLogMapper operationLogMapper;

    @Override
    public void save(OperationLog operationLog) {
        operationLogMapper.insert(operationLog);
    }

    @Override
    public PageResult<OperationLog> page(long pageNum, long pageSize, String operator,
                                         String module, Boolean success,
                                         LocalDateTime startTime, LocalDateTime endTime) {
        long offset = (pageNum - 1) * pageSize;
        List<OperationLog> records = operationLogMapper.selectPage(
                operator, module, success, startTime, endTime, offset, pageSize);
        long total = operationLogMapper.count(operator, module, success, startTime, endTime);
        return PageResult.of(records, total, pageNum, pageSize);
    }
}
