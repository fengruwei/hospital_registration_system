package com.hospital.registration.registration.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.registration.domain.entity.Payment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付单 Mapper（基础设施层）。
 */
@Mapper
public interface PaymentMapper extends BaseMapper<Payment> {
}
