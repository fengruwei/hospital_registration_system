package com.hospital.registration.auth.domain.repository;

import com.hospital.registration.auth.domain.model.SystemConfigKey;

/**
 * 系统参数读取接口。
 */
public interface SystemConfigValueProvider {

    int getInt(SystemConfigKey key);

    boolean getBoolean(SystemConfigKey key);
}
