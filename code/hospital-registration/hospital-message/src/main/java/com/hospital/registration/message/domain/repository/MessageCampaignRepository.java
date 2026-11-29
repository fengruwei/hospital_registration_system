package com.hospital.registration.message.domain.repository;

import com.hospital.registration.message.domain.model.MessageCampaign;
import com.hospital.registration.message.domain.model.MessageTargetView;

import java.util.List;

/**
 * 管理员公告仓储接口。
 */
public interface MessageCampaignRepository {

    List<MessageCampaign> list();

    MessageCampaign findById(Long id);

    void save(MessageCampaign campaign);

    List<MessageTargetView> listActivePatients();

    List<MessageTargetView> listActiveDoctors();

    boolean isActivePatient(Long userId);

    boolean isActiveDoctor(Long userId);

    void fanOut(MessageCampaign campaign);

    void withdraw(Long campaignId);
}
