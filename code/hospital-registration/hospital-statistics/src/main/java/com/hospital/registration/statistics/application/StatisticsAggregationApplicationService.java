package com.hospital.registration.statistics.application;

import com.hospital.registration.statistics.infrastructure.mapper.StatDailyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * 统计日汇总服务。
 */
@Service
@RequiredArgsConstructor
public class StatisticsAggregationApplicationService {

    private final StatDailyMapper statDailyMapper;

    /**
     * 重新计算指定日期区间的日统计汇总。
     *
     * @param start 开始日期，包含
     * @param end 结束日期，不包含
     */
    @Transactional
    public void rebuild(LocalDate start, LocalDate end) {
        statDailyMapper.deleteRange(start, end);
        statDailyMapper.rebuildRange(start, end);
    }

    /**
     * 每日刷新前一天的统计数据。
     */
    @Scheduled(cron = "0 10 1 * * ?")
    @Transactional
    public void refreshYesterday() {
        LocalDate today = LocalDate.now();
        rebuild(today.minusDays(1), today);
    }
}
