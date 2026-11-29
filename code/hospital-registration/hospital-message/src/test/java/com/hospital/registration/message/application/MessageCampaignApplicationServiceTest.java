package com.hospital.registration.message.application;

import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.message.application.dto.MessageCampaignCommand;
import com.hospital.registration.message.domain.enums.MessageCampaignStatus;
import com.hospital.registration.message.domain.enums.MessageTargetType;
import com.hospital.registration.message.domain.model.MessageCampaign;
import com.hospital.registration.message.domain.repository.MessageCampaignRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 管理员公告应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class MessageCampaignApplicationServiceTest {

    @Mock
    private MessageCampaignRepository messageCampaignRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private MessageCampaignApplicationService service;

    @Test
    @DisplayName("创建公告草稿并记录发送管理员")
    void create_success() {
        when(currentUserProvider.currentUserId()).thenReturn(9L);
        org.mockito.Mockito.doAnswer(invocation -> {
            MessageCampaign campaign = invocation.getArgument(0);
            campaign.setId(11L);
            return null;
        }).when(messageCampaignRepository).save(any(MessageCampaign.class));

        MessageCampaignCommand command = new MessageCampaignCommand();
        command.setTitle("系统公告");
        command.setContent("测试内容");
        command.setTargetType(MessageTargetType.ALL_PATIENTS.getCode());

        Long id = service.create(command);

        assertEquals(11L, id);
        verify(messageCampaignRepository).save(any(MessageCampaign.class));
    }

    @Test
    @DisplayName("创建公告时可以指定医生")
    void create_specifiedDoctor_success() {
        when(currentUserProvider.currentUserId()).thenReturn(9L);
        when(messageCampaignRepository.isActiveDoctor(2L)).thenReturn(true);
        org.mockito.Mockito.doAnswer(invocation -> {
            MessageCampaign campaign = invocation.getArgument(0);
            campaign.setId(12L);
            return null;
        }).when(messageCampaignRepository).save(any(MessageCampaign.class));

        MessageCampaignCommand command = new MessageCampaignCommand();
        command.setTitle("医生通知");
        command.setContent("测试内容");
        command.setTargetType(MessageTargetType.SPECIFIED_DOCTOR.getCode());
        command.setTargetUserId(2L);

        Long id = service.create(command);

        assertEquals(12L, id);
        verify(messageCampaignRepository).isActiveDoctor(2L);
        verify(messageCampaignRepository).save(any(MessageCampaign.class));
    }

    @Test
    @DisplayName("发布草稿后写入收件箱")
    void publish_success() {
        MessageCampaign campaign = draftCampaign();
        when(messageCampaignRepository.findById(1L)).thenReturn(campaign);

        service.publish(1L);

        assertEquals(MessageCampaignStatus.PUBLISHED.getCode(), campaign.getStatus());
        verify(messageCampaignRepository).save(campaign);
        verify(messageCampaignRepository).fanOut(campaign);
    }

    @Test
    @DisplayName("已发布公告不能直接编辑")
    void update_rejectPublished() {
        MessageCampaign campaign = draftCampaign();
        campaign.setStatus(MessageCampaignStatus.PUBLISHED.getCode());
        when(messageCampaignRepository.findById(1L)).thenReturn(campaign);

        MessageCampaignCommand command = new MessageCampaignCommand();
        command.setTitle("修改标题");
        command.setContent("修改内容");
        command.setTargetType(MessageTargetType.ALL_PATIENTS.getCode());

        BizException exception = assertThrows(BizException.class,
                () -> service.update(1L, command));

        assertEquals(409, exception.getCode());
        verify(messageCampaignRepository, never()).save(any(MessageCampaign.class));
    }

    @Test
    @DisplayName("撤回公告时移除收件箱消息")
    void withdraw_success() {
        MessageCampaign campaign = draftCampaign();
        campaign.setStatus(MessageCampaignStatus.PUBLISHED.getCode());
        when(messageCampaignRepository.findById(1L)).thenReturn(campaign);

        service.withdraw(1L);

        assertEquals(MessageCampaignStatus.WITHDRAWN.getCode(), campaign.getStatus());
        verify(messageCampaignRepository).withdraw(1L);
    }

    private MessageCampaign draftCampaign() {
        MessageCampaign campaign = new MessageCampaign();
        campaign.setId(1L);
        campaign.setTitle("系统公告");
        campaign.setContent("测试内容");
        campaign.setTargetType(MessageTargetType.ALL_PATIENTS.getCode());
        campaign.setStatus(MessageCampaignStatus.DRAFT.getCode());
        campaign.setSenderId(9L);
        return campaign;
    }
}
