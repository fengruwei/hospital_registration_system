package com.hospital.registration.message.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.message.domain.entity.Message;
import com.hospital.registration.message.domain.repository.MessageRepository;
import com.hospital.registration.message.infrastructure.mapper.MessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 站内消息仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class MessageRepositoryImpl implements MessageRepository {

    private final MessageMapper messageMapper;

    @Override
    public void insertIfAbsent(Message message) {
        messageMapper.insertIfAbsent(message);
    }

    @Override
    public PageResult<Message> page(long pageNum, long pageSize, Integer readFlag) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        if (readFlag != null) {
            wrapper.eq(Message::getReadFlag, readFlag);
        }
        wrapper.orderByDesc(Message::getCreateTime);
        Page<Message> page = messageMapper.selectPage(
                new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(
                page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public int markRead(Long messageId, Long userId) {
        return messageMapper.markRead(messageId, userId);
    }
}
