package com.hospital.registration.auth.application;

import com.hospital.registration.auth.domain.model.OperationLog;
import com.hospital.registration.auth.domain.repository.OperationLogRepository;
import com.hospital.registration.common.api.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 操作日志应用服务。
 */
@Service
@RequiredArgsConstructor
public class OperationLogApplicationService {

    private static final long MAX_PAGE_SIZE = 100L;

    private final OperationLogRepository operationLogRepository;

    /**
     * 独立事务保存操作日志，避免业务回滚导致审计记录丢失。
     *
     * @param operationLog 操作日志
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(OperationLog operationLog) {
        operationLogRepository.save(operationLog);
    }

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
    public PageResult<OperationLog> page(long pageNum, long pageSize, String operator,
                                         String module, Boolean success,
                                         LocalDateTime startTime, LocalDateTime endTime) {
        long safePageNum = Math.max(1L, pageNum);
        long safePageSize = Math.min(MAX_PAGE_SIZE, Math.max(1L, pageSize));
        String safeOperator = StringUtils.hasText(operator) ? operator.trim() : null;
        String safeModule = StringUtils.hasText(module) ? module.trim() : null;
        return operationLogRepository.page(safePageNum, safePageSize, safeOperator,
                safeModule, success, startTime, endTime);
    }
}
