package com.hospital.registration.auth.application;

import com.hospital.registration.auth.application.dto.SystemConfigUpdateCommand;
import com.hospital.registration.auth.domain.model.SystemConfig;
import com.hospital.registration.auth.domain.model.SystemConfigKey;
import com.hospital.registration.auth.domain.repository.SystemConfigRepository;
import com.hospital.registration.auth.domain.repository.SystemConfigValueProvider;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

/**
 * 系统参数应用服务。
 */
@Service
@RequiredArgsConstructor
public class SystemConfigApplicationService implements SystemConfigValueProvider {

    private static final long MAX_PAGE_SIZE = 100L;

    private final SystemConfigRepository systemConfigRepository;

    /**
     * 分页查询系统参数。
     *
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @param keyword 关键字
     * @return 分页结果
     */
    public PageResult<SystemConfig> page(long pageNum, long pageSize, String keyword) {
        long safePageNum = Math.max(1L, pageNum);
        long safePageSize = Math.min(MAX_PAGE_SIZE, Math.max(1L, pageSize));
        String safeKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return systemConfigRepository.page(safePageNum, safePageSize, safeKeyword);
    }

    /**
     * 修改系统参数值。
     *
     * @param configKey 参数键
     * @param command 修改命令
     */
    @Transactional
    public void update(String configKey, SystemConfigUpdateCommand command) {
        SystemConfig config = requireConfig(configKey);
        String value = command.getConfigValue().trim();
        config.getValueType().validate(value);
        int affected = systemConfigRepository.updateValue(config.getConfigKey(), value);
        if (affected == 0) {
            throw BizException.of(409, "系统参数已被删除或修改失败");
        }
    }

    /**
     * 查询整数参数，不存在时返回默认值。
     *
     * @param key 参数键
     * @return 整数参数值
     */
    public int getInt(SystemConfigKey key) {
        String value = getValue(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return Integer.parseInt(key.getDefaultValue());
        }
    }

    /**
     * 查询小数参数，不存在时返回默认值。
     *
     * @param key 参数键
     * @return 小数参数值
     */
    public BigDecimal getDecimal(SystemConfigKey key) {
        String value = getValue(key);
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            return new BigDecimal(key.getDefaultValue());
        }
    }

    /**
     * 查询布尔参数，不存在时返回默认值。
     *
     * @param key 参数键
     * @return 布尔参数值
     */
    public boolean getBoolean(SystemConfigKey key) {
        return Boolean.parseBoolean(getValue(key));
    }

    private String getValue(SystemConfigKey key) {
        return systemConfigRepository.findByKey(key.getKey())
                .map(SystemConfig::getConfigValue)
                .orElse(key.getDefaultValue());
    }

    private SystemConfig requireConfig(String configKey) {
        if (!StringUtils.hasText(configKey)) {
            throw BizException.of(400, "参数键不能为空");
        }
        SystemConfig config = systemConfigRepository.findByKey(configKey.trim())
                .orElseThrow(() -> BizException.of(404, "系统参数不存在"));
        return config;
    }
}
