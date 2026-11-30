package com.hospital.registration.statistics.infrastructure.repository;

import com.hospital.registration.statistics.domain.repository.StatisticsRepository;
import com.hospital.registration.statistics.infrastructure.mapper.StatDailyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 统计聚合仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class StatisticsRepositoryImpl implements StatisticsRepository {

    private final StatDailyMapper statDailyMapper;

    @Override
    public List<Map<String, Object>> countByDept(LocalDate start, LocalDate end) {
        return statDailyMapper.countByDept(start, end);
    }

    @Override
    public List<Map<String, Object>> countByDoctor(LocalDate start, LocalDate end) {
        return statDailyMapper.countByDoctor(start, end);
    }

    @Override
    public Map<String, Object> noShowRate(LocalDate start, LocalDate end) {
        return statDailyMapper.noShowRate(start, end);
    }

    @Override
    public Map<String, Object> income(LocalDate start, LocalDate end) {
        return statDailyMapper.income(start, end);
    }

    @Override
    public long countRange(LocalDate start, LocalDate end) {
        return statDailyMapper.countRange(start, end);
    }

    @Override
    public void rebuild(LocalDate start, LocalDate end) {
        statDailyMapper.deleteRange(start, end);
        statDailyMapper.rebuildRange(start, end);
    }
}
