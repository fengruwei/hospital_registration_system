package com.hospital.registration.schedule.application;

import com.hospital.registration.common.enums.ScheduleStatus;
import com.hospital.registration.common.enums.SourceStatus;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.application.dto.ScheduleUpdateCommand;
import com.hospital.registration.schedule.application.dto.ScheduleAvailabilityView;
import com.hospital.registration.schedule.application.dto.SourceView;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.entity.Source;
import com.hospital.registration.schedule.domain.repository.ScheduleApplicationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 排班修改应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class ScheduleApplicationServiceTest {

    @Mock
    private ScheduleApplicationRepository scheduleRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @InjectMocks
    private ScheduleApplicationService service;

    @Test
    @DisplayName("有有效挂号时禁止修改医生")
    void update_rejectsStructuralChangeWithRegistrations() {
        Schedule schedule = currentSchedule();
        when(scheduleRepository.findSchedule(1L)).thenReturn(schedule);

        ScheduleUpdateCommand command = command();
        command.setDoctorId(2L);

        assertThrows(BizException.class, () -> service.update(1L, command, true));
        verify(scheduleRepository, never()).updateSchedule(any());
    }

    @Test
    @DisplayName("有有效挂号时允许调价和扩容")
    void update_allowsPriceChangeAndExpansionWithRegistrations() {
        Schedule schedule = currentSchedule();
        when(scheduleRepository.findSchedule(1L)).thenReturn(schedule);
        when(scheduleRepository.findSources(1L))
                .thenReturn(List.of(source(1, 1), source(2, 0)));

        ScheduleUpdateCommand command = command();
        command.setTotalNum(3);
        command.setRegFee(new BigDecimal("35.00"));

        service.update(1L, command, true);

        ArgumentCaptor<Source> captor = ArgumentCaptor.forClass(Source.class);
        verify(scheduleRepository).insertSource(captor.capture());
        assertEquals(3, captor.getValue().getSourceNo());
        verify(scheduleRepository).updateSchedule(schedule);
    }

    @Test
    @DisplayName("无有效挂号时可缩减未占用号源")
    void update_shrinksUnusedSourcesWithoutRegistrations() {
        Schedule schedule = currentSchedule();
        when(scheduleRepository.findSchedule(1L)).thenReturn(schedule);
        when(scheduleRepository.findSources(1L)).thenReturn(List.of(
                source(1, SourceStatus.AVAILABLE.getCode()),
                source(2, SourceStatus.AVAILABLE.getCode())));

        ScheduleUpdateCommand command = command();
        command.setTotalNum(1);

        service.update(1L, command, false);

        verify(scheduleRepository).deleteSources(any());
    }

    @Test
    @DisplayName("查询排班真实可用号源余量")
    void availability_returnsRealCount() {
        when(scheduleRepository.findSchedule(1L)).thenReturn(currentSchedule());
        when(scheduleRepository.countAvailable(1L, SourceStatus.AVAILABLE.getCode())).thenReturn(1);

        ScheduleAvailabilityView result = service.availability(1L);

        assertEquals(2, result.getTotalNum());
        assertEquals(1, result.getAvailableNum());
    }

    @Test
    @DisplayName("查询排班可用号源详情")
    void availableSources_returnsSourceDetails() {
        when(scheduleRepository.findSchedule(1L)).thenReturn(currentSchedule());
        when(scheduleRepository.findAvailable(1L, SourceStatus.AVAILABLE.getCode()))
                .thenReturn(List.of(source(1, SourceStatus.AVAILABLE.getCode())));

        List<SourceView> result = service.availableSources(1L);

        assertEquals(1, result.size());
        assertEquals(1, result.get(0).getSourceNo());
    }

    private Schedule currentSchedule() {
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setDeptId(1L);
        schedule.setDoctorId(1L);
        schedule.setWorkDate(LocalDate.now().plusDays(1));
        schedule.setPeriod(0);
        schedule.setTotalNum(2);
        schedule.setRegFee(new BigDecimal("20.00"));
        schedule.setStatus(ScheduleStatus.NORMAL.getCode());
        return schedule;
    }

    private ScheduleUpdateCommand command() {
        ScheduleUpdateCommand command = new ScheduleUpdateCommand();
        command.setDeptId(1L);
        command.setDoctorId(1L);
        command.setWorkDate(LocalDate.now().plusDays(1));
        command.setPeriod(0);
        command.setTotalNum(2);
        command.setRegFee(new BigDecimal("20.00"));
        return command;
    }

    private Source source(int sourceNo, int status) {
        Source source = new Source();
        source.setId((long) sourceNo);
        source.setScheduleId(1L);
        source.setSourceNo(sourceNo);
        source.setStatus(status);
        return source;
    }
}
