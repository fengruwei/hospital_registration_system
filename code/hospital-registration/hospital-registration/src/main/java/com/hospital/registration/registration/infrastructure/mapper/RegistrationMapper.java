package com.hospital.registration.registration.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.registration.domain.entity.Registration;
import org.apache.ibatis.annotations.Mapper;

/**
 * 挂号单 Mapper（基础设施层）。
 * <p>乐观锁通过实体上的 @Version 字段由 MyBatis-Plus 自动处理。</p>
 */
@Mapper
public interface RegistrationMapper extends BaseMapper<Registration> {
}
