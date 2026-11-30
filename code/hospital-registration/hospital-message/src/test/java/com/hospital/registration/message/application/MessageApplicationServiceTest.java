package com.hospital.registration.message.application;

import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.message.domain.repository.MessageRepository;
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
    private MessageRepository messageRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private MessageApplicationService service;

    @Test
    @DisplayName("标记本人消息已读")
    void markRead_updatesOwnMessage() {
        when(currentUserProvider.currentUser())
                .thenReturn(new CurrentUser(4L, List.of("PATIENT"), null));
        when(messageRepository.markRead(20L, 4L)).thenReturn(1);

        service.markRead(20L);

        verify(messageRepository).markRead(20L, 4L);
    }

    @Test
    @DisplayName("不能标记他人消息已读")
    void markRead_rejectsOtherMessage() {
        when(currentUserProvider.currentUser())
                .thenReturn(new CurrentUser(4L, List.of("PATIENT"), null));
        when(messageRepository.markRead(20L, 4L)).thenReturn(0);

        assertThrows(BizException.class, () -> service.markRead(20L));
    }
}
