package com.hospital.registration.message.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.hospital.registration.auth.application.SystemConfigApplicationService;
import com.hospital.registration.auth.domain.model.SystemConfigKey;
import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.service.RegistrationStateMachine;
import com.hospital.registration.registration.infrastructure.mapper.RegistrationMapper;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.infrastructure.mapper.ScheduleMapper;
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
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledTasks {

    private final RegistrationMapper registrationMapper;
    private final ScheduleMapper scheduleMapper;
    private final MessageApplicationService messageApplicationService;
    private final RegistrationStateMachine stateMachine;
    private final SystemConfigApplicationService systemConfigApplicationService;

    /**
     * 就诊前一日提醒：每天 18:00 扫描明日待就诊的挂号单，推送站内信。
     */
    @Scheduled(cron = "0 0 18 * * ?")
    public void remindTomorrow() {
        if (!systemConfigApplicationService.getBoolean(SystemConfigKey.VISIT_REMINDER_ENABLED)) {
            log.info("就诊提醒已关闭，跳过本次推送");
            return;
        }
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        // 查询明日排班
        List<Schedule> schedules = scheduleMapper.selectList(
                new LambdaQueryWrapper<Schedule>().eq(Schedule::getWorkDate, tomorrow));
        if (schedules.isEmpty()) {
            return;
        }
        List<Long> scheduleIds = schedules.stream().map(Schedule::getId).toList();
        // 查询这些排班下待就诊的挂号单
        List<Registration> regs = registrationMapper.selectList(
                new LambdaQueryWrapper<Registration>()
                        .in(Registration::getScheduleId, scheduleIds)
                        .eq(Registration::getStatus, RegStatus.PENDING_VISIT.getCode()));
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
        int timeoutMinutes = systemConfigApplicationService.getInt(
                SystemConfigKey.PAYMENT_TIMEOUT_MINUTES);
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(timeoutMinutes);
        List<Registration> regs = registrationMapper.selectList(
                new LambdaQueryWrapper<Registration>()
                        .eq(Registration::getStatus, RegStatus.PENDING_PAY.getCode())
                        .lt(Registration::getCreateTime, deadline));
        for (Registration reg : regs) {
            try {
                stateMachine.onCancelled(reg, CancelReason.PAYMENT_TIMEOUT);
                registrationMapper.updateById(reg);
            } catch (Exception e) {
                log.warn("关单失败 regId={}: {}", reg.getId(), e.getMessage());
            }
        }
        log.info("超时关单：关闭 {} 条超时订单", regs.size());
    }

    /**
     * 爽约标记：每天 12:30 扫描待就诊但就诊日已过仍未报到的挂号单，标记爽约。
     */
    @Scheduled(cron = "0 30 12 * * ?")
    public void markNoShow() {
        // 查询待就诊状态的挂号单
        List<Registration> regs = registrationMapper.selectList(
                new LambdaQueryWrapper<Registration>()
                        .eq(Registration::getStatus, RegStatus.PENDING_VISIT.getCode()));
        int count = 0;
        for (Registration reg : regs) {
            Schedule schedule = scheduleMapper.selectById(reg.getScheduleId());
            if (schedule != null && schedule.getWorkDate().isBefore(LocalDate.now())) {
                try {
                    stateMachine.onNoShow(reg);
                    registrationMapper.updateById(reg);
                    count++;
                } catch (Exception e) {
                    log.warn("爽约标记失败 regId={}: {}", reg.getId(), e.getMessage());
                }
            }
        }
        log.info("爽约标记：处理 {} 条", count);
    }
}
