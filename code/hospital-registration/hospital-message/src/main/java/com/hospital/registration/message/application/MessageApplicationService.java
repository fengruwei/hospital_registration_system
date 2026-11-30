package com.hospital.registration.message.application;

import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.message.domain.entity.Message;
import com.hospital.registration.message.domain.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 消息应用服务：消息创建、列表查询、已读标记。
 */
@Service
@RequiredArgsConstructor
public class MessageApplicationService {

    private final MessageRepository messageRepository;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 发送站内消息。
     */
    public void send(Long userId, MessageType type, Long bizId, String title, String content) {
        sendIfAbsent(userId, type, bizId, title, content);
    }

    /**
     * 幂等发送站内消息，同一业务事件只保留一条。
     *
     * @param userId 接收用户 ID
     * @param type 消息类型
     * @param bizId 业务 ID
     * @param title 消息标题
     * @param content 消息内容
     */
    public void sendIfAbsent(Long userId, MessageType type, Long bizId, String title, String content) {
        Message message = new Message();
        message.setUserId(userId);
        message.setBizType(type.getCode());
        message.setBizId(bizId);
        message.setTitle(title);
        message.setContent(content);
        message.setReadFlag(0);
        messageRepository.insertIfAbsent(message);
    }

    /**
     * 分页查询当前用户的消息（行级隔离自动生效）。
     */
    public PageResult<Message> page(long pageNum, long pageSize, Integer readFlag) {
        return messageRepository.page(pageNum, pageSize, readFlag);
    }

    /**
     * 标记消息已读。
     */
    public void markRead(Long messageId) {
        CurrentUser currentUser = currentUserProvider.currentUser();
        if (currentUser == null || currentUser.userId() == null) {
            throw BizException.of(401, "未登录");
        }
        int affected = messageRepository.markRead(messageId, currentUser.userId());
        if (affected == 0) {
            throw BizException.of(404, "消息不存在或无权操作");
        }
    }
}
