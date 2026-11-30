package com.hospital.registration.statistics.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 统计聚合仓储。
 */
public interface StatisticsRepository {

    List<Map<String, Object>> countByDept(LocalDate start, LocalDate end);

    List<Map<String, Object>> countByDoctor(LocalDate start, LocalDate end);

    Map<String, Object> noShowRate(LocalDate start, LocalDate end);

    Map<String, Object> income(LocalDate start, LocalDate end);

    long countRange(LocalDate start, LocalDate end);

    void rebuild(LocalDate start, LocalDate end);
}
