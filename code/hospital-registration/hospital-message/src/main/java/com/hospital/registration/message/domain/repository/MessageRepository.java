package com.hospital.registration.message.domain.repository;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.message.domain.entity.Message;

/**
 * 站内消息仓储。
 */
public interface MessageRepository {

    void insertIfAbsent(Message message);

    PageResult<Message> page(long pageNum, long pageSize, Integer readFlag);

    int markRead(Long messageId, Long userId);
}
