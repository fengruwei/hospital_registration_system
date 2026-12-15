package com.hospital.registration.message.application;

import com.hospital.registration.auth.domain.model.SystemConfigKey;
import com.hospital.registration.auth.domain.repository.SystemConfigValueProvider;
import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationTaskRepository;
import com.hospital.registration.registration.domain.service.RegistrationStateMachine;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.repository.ScheduleQueryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时任务（C3 复杂度核心）：
 * <ul>
 *   <li>就诊前一日提醒推送</li>
 *   <li>超时未支付订单自动关闭</li>
 *   <li>就诊日未报到自动标记爽约</li>
 *   <li>失败消息事件定时补偿</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledTasks {

    private final RegistrationTaskRepository registrationTaskRepository;
    private final ScheduleQueryRepository scheduleQueryRepository;
    private final MessageApplicationService messageApplicationService;
    private final RegistrationStateMachine stateMachine;
    private final SystemConfigValueProvider systemConfigValueProvider;
    private final RegistrationApplicationService registrationApplicationService;
    private final MessageCompensationApplicationService compensationApplicationService;

    /**
     * 就诊前一日提醒：每天 18:00 扫描明日待就诊的挂号单，推送站内信。
     */
    @Scheduled(cron = "0 0 18 * * ?")
    public void remindTomorrow() {
        if (!systemConfigValueProvider.getBoolean(SystemConfigKey.VISIT_REMINDER_ENABLED)) {
            log.info("就诊提醒已关闭，跳过本次推送");
            return;
        }
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        // 查询明日排班
        List<Schedule> schedules = scheduleQueryRepository.findByWorkDate(tomorrow);
        if (schedules.isEmpty()) {
            return;
        }
        List<Long> scheduleIds = schedules.stream().map(Schedule::getId).toList();
        // 查询这些排班下待就诊的挂号单
        List<Registration> regs =
                registrationTaskRepository.findPendingVisitByScheduleIds(scheduleIds);
        for (Registration reg : regs) {
            messageApplicationService.send(reg.getUserId(), MessageType.VISIT_REMIND, reg.getId(),
                    "就诊提醒", "您明日有就诊安排，请按时就诊。");
        }
        log.info("就诊前一日提醒：处理 {} 条待就诊挂号单", regs.size());
    }

    /**
     * 超时未支付关单：每 5 分钟扫描创建超 15 分钟仍待支付的挂号单，自动关闭。
     */
    @Scheduled(fixedDelay = 300000, initialDelay = 60000)
    public void closeTimeoutOrders() {
        int timeoutMinutes = systemConfigValueProvider.getInt(
                SystemConfigKey.PAYMENT_TIMEOUT_MINUTES);
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(timeoutMinutes);
        List<Registration> regs =
                registrationTaskRepository.findPendingPayCreatedBefore(deadline);
        int closed = 0;
        for (Registration reg : regs) {
            try {
                if (registrationApplicationService.expirePendingPayment(reg.getId())) {
                    closed++;
                }
            } catch (Exception e) {
                log.warn("关单失败 regId={}: {}", reg.getId(), e.getMessage());
            }
        }
        log.info("超时关单：关闭 {} 条超时订单", closed);
    }

    /**
     * 爽约标记：每天 12:30 扫描待就诊但就诊日已过仍未报到的挂号单，标记爽约。
     */
    @Scheduled(cron = "0 30 12 * * ?")
    public void markNoShow() {
        // 查询待就诊状态的挂号单
        List<Registration> regs = registrationTaskRepository.findAllPendingVisit();
        int count = 0;
        for (Registration reg : regs) {
            Schedule schedule = scheduleQueryRepository.findById(reg.getScheduleId());
            if (schedule != null && schedule.getWorkDate().isBefore(LocalDate.now())) {
                try {
                    stateMachine.onNoShow(reg);
                    updateRegistration(reg);
                    count++;
                } catch (Exception e) {
                    log.warn("爽约标记失败 regId={}: {}", reg.getId(), e.getMessage());
                }
            }
        }
        log.info("爽约标记：处理 {} 条", count);
    }

    /**
     * 补偿重试失败的消息事件。
     */
    @Scheduled(fixedDelay = 120000, initialDelay = 90000)
    public void retryFailedMessageEvents() {
        int succeeded = compensationApplicationService.retryDue();
        if (succeeded > 0) {
            log.info("消息补偿重试成功 {} 条", succeeded);
        }
    }

    private void updateRegistration(Registration registration) {
        registrationTaskRepository.updateStatusWithVersion(registration);
    }
}
