package com.hospital.registration.message.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.message.domain.entity.Message;
import com.hospital.registration.message.infrastructure.mapper.MessageMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 消息应用服务：消息创建、列表查询、已读标记。
 */
@Service
@RequiredArgsConstructor
public class MessageApplicationService {

    private final MessageMapper messageMapper;

    /**
     * 发送站内消息。
     */
    public void send(Long userId, MessageType type, Long bizId, String title, String content) {
        Message message = new Message();
        message.setUserId(userId);
        message.setBizType(type.getCode());
        message.setBizId(bizId);
        message.setTitle(title);
        message.setContent(content);
        message.setReadFlag(0);
        messageMapper.insert(message);
    }

    /**
     * 分页查询当前用户的消息（行级隔离自动生效）。
     */
    public PageResult<Message> page(long pageNum, long pageSize, Integer readFlag) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        if (readFlag != null) {
            wrapper.eq(Message::getReadFlag, readFlag);
        }
        wrapper.orderByDesc(Message::getCreateTime);
        Page<Message> page = messageMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 标记消息已读。
     */
    public void markRead(Long messageId) {
        Message message = messageMapper.selectById(messageId);
        if (message != null) {
            message.setReadFlag(1);
            messageMapper.updateById(message);
        }
    }
}
