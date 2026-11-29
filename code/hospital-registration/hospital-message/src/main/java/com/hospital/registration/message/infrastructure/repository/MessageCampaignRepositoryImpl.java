package com.hospital.registration.message.infrastructure.repository;

import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.message.domain.model.MessageCampaign;
import com.hospital.registration.message.domain.model.MessageTargetView;
import com.hospital.registration.message.domain.repository.MessageCampaignRepository;
import com.hospital.registration.message.infrastructure.mapper.MessageCampaignMapper;
import com.hospital.registration.message.infrastructure.mapper.MessageRecipientMapper;
import com.hospital.registration.message.domain.entity.Message;
import com.hospital.registration.message.infrastructure.mapper.MessageMapper;
import com.hospital.registration.message.domain.enums.MessageTargetType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 管理员公告仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class MessageCampaignRepositoryImpl implements MessageCampaignRepository {

    private final MessageCampaignMapper campaignMapper;
    private final MessageRecipientMapper recipientMapper;
    private final MessageMapper messageMapper;

    @Override
    public List<MessageCampaign> list() {
        return campaignMapper.selectAll();
    }

    @Override
    public MessageCampaign findById(Long id) {
        return campaignMapper.selectById(id);
    }

    @Override
    public void save(MessageCampaign campaign) {
        if (campaign.getId() == null) {
            campaignMapper.insert(campaign);
        } else {
            campaignMapper.update(campaign);
        }
    }

    @Override
    public List<MessageTargetView> listActivePatients() {
        return recipientMapper.selectActivePatients();
    }

    @Override
    public List<MessageTargetView> listActiveDoctors() {
        return recipientMapper.selectActiveDoctors();
    }

    @Override
    public boolean isActivePatient(Long userId) {
        return recipientMapper.countActivePatient(userId) > 0;
    }

    @Override
    public boolean isActiveDoctor(Long userId) {
        return recipientMapper.countActiveDoctor(userId) > 0;
    }

    @Override
    public void fanOut(MessageCampaign campaign) {
        List<Long> userIds;
        if (campaign.getTargetType() == MessageTargetType.ALL_PATIENTS.getCode()) {
            userIds = recipientMapper.selectActivePatients().stream()
                    .map(MessageTargetView::getId)
                    .toList();
        } else if (campaign.getTargetType() == MessageTargetType.ALL_DOCTORS.getCode()) {
            userIds = recipientMapper.selectActiveDoctors().stream()
                    .map(MessageTargetView::getId)
                    .toList();
        } else {
            userIds = List.of(campaign.getTargetUserId());
        }
        for (Long userId : userIds) {
            Message message = new Message();
            message.setUserId(userId);
            message.setBizType(MessageType.SYSTEM_NOTICE.getCode());
            message.setBizId(campaign.getId());
            message.setTitle(campaign.getTitle());
            message.setContent(campaign.getContent());
            message.setReadFlag(0);
            messageMapper.insert(message);
        }
    }

    @Override
    public void withdraw(Long campaignId) {
        recipientMapper.deleteRecipients(campaignId);
    }
}
