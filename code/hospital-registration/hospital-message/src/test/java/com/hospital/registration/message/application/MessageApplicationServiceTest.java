package com.hospital.registration.message.application;

import com.hospital.registration.auth.infrastructure.security.LoginUser;
import com.hospital.registration.auth.infrastructure.security.UserContext;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.message.infrastructure.mapper.MessageMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 消息应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class MessageApplicationServiceTest {

    @Mock
    private MessageMapper messageMapper;

    @InjectMocks
    private MessageApplicationService service;

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    @DisplayName("标记本人消息已读")
    void markRead_updatesOwnMessage() {
        LoginUser user = new LoginUser();
        user.setUserId(4L);
        user.setRoles(List.of("PATIENT"));
        UserContext.set(user);
        when(messageMapper.markRead(20L, 4L)).thenReturn(1);

        service.markRead(20L);

        verify(messageMapper).markRead(20L, 4L);
    }

    @Test
    @DisplayName("不能标记他人消息已读")
    void markRead_rejectsOtherMessage() {
        LoginUser user = new LoginUser();
        user.setUserId(4L);
        user.setRoles(List.of("PATIENT"));
        UserContext.set(user);
        when(messageMapper.markRead(20L, 4L)).thenReturn(0);

        assertThrows(BizException.class, () -> service.markRead(20L));
    }
}
