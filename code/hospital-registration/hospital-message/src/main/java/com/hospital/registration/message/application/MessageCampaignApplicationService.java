package com.hospital.registration.message.application;

import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.message.application.dto.MessageCampaignCommand;
import com.hospital.registration.message.domain.enums.MessageCampaignStatus;
import com.hospital.registration.message.domain.enums.MessageTargetType;
import com.hospital.registration.message.domain.model.MessageCampaign;
import com.hospital.registration.message.domain.model.MessageTargetView;
import com.hospital.registration.message.domain.repository.MessageCampaignRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理员公告应用服务：草稿、编辑、发布、撤回。
 */
@Service
@RequiredArgsConstructor
public class MessageCampaignApplicationService {

    private final MessageCampaignRepository messageCampaignRepository;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 查询全部公告。
     */
    public List<MessageCampaign> list() {
        return messageCampaignRepository.list();
    }

    /**
     * 查询可作为公告目标的患者。
     */
    public List<MessageTargetView> listPatients() {
        return messageCampaignRepository.listActivePatients();
    }

    /**
     * 查询可作为公告目标的医生。
     *
     * @return 医生列表
     */
    public List<MessageTargetView> listDoctors() {
        return messageCampaignRepository.listActiveDoctors();
    }

    /**
     * 创建公告草稿。
     */
    @Transactional
    public Long create(MessageCampaignCommand command) {
        Long senderId = currentUserProvider.currentUserId();
        if (senderId == null) {
            throw BizException.of(401, "未登录");
        }
        validateTarget(command);

        MessageCampaign campaign = new MessageCampaign();
        campaign.setTitle(command.getTitle().trim());
        campaign.setContent(command.getContent().trim());
        campaign.setTargetType(command.getTargetType());
        campaign.setTargetUserId(command.getTargetUserId());
        campaign.setStatus(MessageCampaignStatus.DRAFT.getCode());
        campaign.setSenderId(senderId);
        messageCampaignRepository.save(campaign);
        return campaign.getId();
    }

    /**
     * 编辑公告草稿；已发布公告不允许直接编辑。
     */
    @Transactional
    public void update(Long id, MessageCampaignCommand command) {
        MessageCampaign campaign = requireDraft(id);
        validateTarget(command);
        campaign.setTitle(command.getTitle().trim());
        campaign.setContent(command.getContent().trim());
        campaign.setTargetType(command.getTargetType());
        campaign.setTargetUserId(command.getTargetUserId());
        messageCampaignRepository.save(campaign);
    }

    /**
     * 发布公告并向目标患者批量发送站内信。
     */
    @Transactional
    public void publish(Long id) {
        MessageCampaign campaign = requireDraft(id);
        validateTarget(campaign);
        campaign.setStatus(MessageCampaignStatus.PUBLISHED.getCode());
        campaign.setPublishTime(LocalDateTime.now());
        messageCampaignRepository.save(campaign);
        messageCampaignRepository.fanOut(campaign);
    }

    /**
     * 撤回已发布公告，并移除未独立归档的收件箱消息。
     */
    @Transactional
    public void withdraw(Long id) {
        MessageCampaign campaign = requireCampaign(id);
        if (campaign.getStatus() == null
                || campaign.getStatus() != MessageCampaignStatus.PUBLISHED.getCode()) {
            throw BizException.of(409, "仅已发布公告可撤回");
        }
        campaign.setStatus(MessageCampaignStatus.WITHDRAWN.getCode());
        messageCampaignRepository.save(campaign);
        messageCampaignRepository.withdraw(id);
    }

    private MessageCampaign requireCampaign(Long id) {
        MessageCampaign campaign = messageCampaignRepository.findById(id);
        if (campaign == null) {
            throw BizException.of(404, "公告不存在");
        }
        return campaign;
    }

    private MessageCampaign requireDraft(Long id) {
        MessageCampaign campaign = requireCampaign(id);
        if (campaign.getStatus() == null
                || campaign.getStatus() != MessageCampaignStatus.DRAFT.getCode()) {
            throw BizException.of(409, "仅草稿状态公告可编辑或发布");
        }
        return campaign;
    }

    private void validateTarget(MessageCampaignCommand command) {
        MessageTargetType targetType = MessageTargetType.of(command.getTargetType());
        if (targetType == MessageTargetType.SPECIFIED_PATIENT) {
            if (command.getTargetUserId() == null) {
                throw BizException.of(400, "请选择指定患者");
            }
            if (!messageCampaignRepository.isActivePatient(command.getTargetUserId())) {
                throw BizException.of(409, "指定用户不是有效患者");
            }
        } else if (targetType == MessageTargetType.SPECIFIED_DOCTOR) {
            if (command.getTargetUserId() == null) {
                throw BizException.of(400, "请选择指定医生");
            }
            if (!messageCampaignRepository.isActiveDoctor(command.getTargetUserId())) {
                throw BizException.of(409, "指定用户不是有效医生");
            }
        } else {
            command.setTargetUserId(null);
        }
    }

    private void validateTarget(MessageCampaign campaign) {
        MessageTargetType targetType = MessageTargetType.of(campaign.getTargetType());
        if (targetType == MessageTargetType.SPECIFIED_PATIENT
                && (campaign.getTargetUserId() == null
                || !messageCampaignRepository.isActivePatient(campaign.getTargetUserId()))) {
            throw BizException.of(409, "公告目标患者已失效");
        }
        if (targetType == MessageTargetType.SPECIFIED_DOCTOR
                && (campaign.getTargetUserId() == null
                || !messageCampaignRepository.isActiveDoctor(campaign.getTargetUserId()))) {
            throw BizException.of(409, "公告目标医生已失效");
        }
    }
}
