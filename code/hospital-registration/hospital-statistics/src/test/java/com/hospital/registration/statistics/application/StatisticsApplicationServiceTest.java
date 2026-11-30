package com.hospital.registration.statistics.application;

import com.hospital.registration.statistics.domain.repository.StatisticsRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 统计看板应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class StatisticsApplicationServiceTest {

    @Mock
    private StatisticsRepository statisticsRepository;

    @Mock
    private StatisticsAggregationApplicationService aggregationService;

    @InjectMocks
    private StatisticsApplicationService service;

    @Test
    @DisplayName("统计区间无数据时先重建汇总再返回看板")
    void dashboard_rebuildsMissingRange() {
        LocalDate start = LocalDate.of(2026, 11, 20);
        LocalDate end = LocalDate.of(2026, 11, 22);
        when(statisticsRepository.countRange(start, end.plusDays(1))).thenReturn(0L);
        when(statisticsRepository.countByDept(start, end.plusDays(1)))
                .thenReturn(List.of(Map.of("name", "内科", "value", 2)));
        when(statisticsRepository.countByDoctor(start, end.plusDays(1)))
                .thenReturn(List.of(Map.of("name", "李医生", "value", 1)));
        when(statisticsRepository.noShowRate(start, end.plusDays(1)))
                .thenReturn(Map.of("total", 4L, "no_show", 1L));
        when(statisticsRepository.income(start, end.plusDays(1)))
                .thenReturn(Map.of("income", new BigDecimal("40.00")));

        Map<String, Object> result = service.dashboard(start, end);

        verify(aggregationService).rebuild(start, end.plusDays(1));
        assertEquals(new BigDecimal("40.00"), result.get("income"));
        assertEquals(0.25, ((Map<?, ?>) result.get("noShowStat")).get("rate"));
    }
}
