package com.hospital.registration.statistics.application;

import com.hospital.registration.statistics.domain.repository.StatisticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计应用服务（C4 复杂度核心）：四维统计看板。
 * <p>全部采用 SQL 聚合查询，禁止 for 循环查库。</p>
 */
@Service
@RequiredArgsConstructor
public class StatisticsApplicationService {

    private final StatisticsRepository statisticsRepository;
    private final StatisticsAggregationApplicationService statisticsAggregationApplicationService;

    /**
     * 统计看板数据（四维：挂号量/接诊量/爽约率/收入）。
     */
    public Map<String, Object> dashboard(LocalDate start, LocalDate end) {
        LocalDate startTime = start;
        LocalDate endTime = end.plusDays(1);
        if (statisticsRepository.countRange(startTime, endTime) == 0) {
            statisticsAggregationApplicationService.rebuild(startTime, endTime);
        }
        Map<String, Object> result = new HashMap<>();

        // 1. 科室挂号量
        result.put("deptStats", statisticsRepository.countByDept(startTime, endTime));
        // 2. 医生接诊工作量
        result.put("doctorStats", statisticsRepository.countByDoctor(startTime, endTime));
        // 3. 爽约率
        Map<String, Object> noShow = statisticsRepository.noShowRate(startTime, endTime);
        long total = noShow.get("total") == null ? 0 : ((Number) noShow.get("total")).longValue();
        long noShowCount = noShow.get("no_show") == null ? 0 : ((Number) noShow.get("no_show")).longValue();
        Map<String, Object> noShowStat = new HashMap<>();
        noShowStat.put("noShow", noShowCount);
        noShowStat.put("total", total);
        noShowStat.put("rate", total == 0 ? 0.0 : (double) noShowCount / total);
        result.put("noShowStat", noShowStat);
        // 4. 挂号收入
        Map<String, Object> incomeMap = statisticsRepository.income(startTime, endTime);
        BigDecimal income = incomeMap.get("income") == null
                ? BigDecimal.ZERO : new BigDecimal(incomeMap.get("income").toString());
        result.put("income", income);

        return result;
    }
}
