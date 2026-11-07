package com.hospital.registration.message.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.message.domain.entity.Message;
import org.apache.ibatis.annotations.Mapper;

/**
 * 站内消息 Mapper（基础设施层）。
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}
