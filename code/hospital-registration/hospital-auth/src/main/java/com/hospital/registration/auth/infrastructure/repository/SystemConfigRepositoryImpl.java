package com.hospital.registration.auth.infrastructure.repository;

import com.hospital.registration.auth.domain.model.SystemConfig;
import com.hospital.registration.auth.domain.repository.SystemConfigRepository;
import com.hospital.registration.auth.infrastructure.mapper.SystemConfigMapper;
import com.hospital.registration.common.api.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 系统参数仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class SystemConfigRepositoryImpl implements SystemConfigRepository {

    private final SystemConfigMapper systemConfigMapper;

    @Override
    public PageResult<SystemConfig> page(long pageNum, long pageSize, String keyword) {
        long offset = (pageNum - 1) * pageSize;
        List<SystemConfig> records = systemConfigMapper.selectPage(keyword, offset, pageSize);
        long total = systemConfigMapper.count(keyword);
        return PageResult.of(records, total, pageNum, pageSize);
    }

    @Override
    public Optional<SystemConfig> findByKey(String configKey) {
        return Optional.ofNullable(systemConfigMapper.selectByKey(configKey));
    }

    @Override
    public int updateValue(String configKey, String configValue) {
        return systemConfigMapper.updateValue(configKey, configValue);
    }
}
