package com.yantuji.module.stats;

import com.yantuji.module.stats.dto.StatsDtos;
import com.yantuji.module.stats.service.DashboardService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    @Test
    void dashboardAggregatesSharesTrendsAndHeatmap() {
        List<DashboardService.SessionPoint> points = List.of(
                new DashboardService.SessionPoint(TODAY, "数学", 3600L),
                new DashboardService.SessionPoint(TODAY.minusDays(1), "数学", 7200L),
                new DashboardService.SessionPoint(TODAY.minusDays(3), "英语", 1800L),
                new DashboardService.SessionPoint(TODAY.minusDays(7), "政治", 3600L));

        StatsDtos.DashboardVO vo = DashboardService.build(TODAY, points, 30);

        assertEquals(7, vo.trend7().size());
        assertEquals(30, vo.trend30().size());
        assertEquals(30, vo.heatmap().size());
        assertEquals(3600L, vo.trend30().get(29).seconds());
        assertEquals(3, vo.subjectShares().size());
        assertEquals("数学", vo.subjectShares().get(0).subject());
        assertEquals(66.67d, vo.subjectShares().get(0).percent(), 1e-9);
        assertEquals(2, vo.streakDays());
        assertFalse(vo.broken());
        assertTrue(vo.checkinHint().contains("连续打卡 2 天"));
    }

    @Test
    void brokenDaysCountsGapSinceLastStudy() {
        List<DashboardService.SessionPoint> points = List.of(
                new DashboardService.SessionPoint(TODAY.minusDays(3), "数学", 1800L));

        StatsDtos.DashboardVO vo = DashboardService.build(TODAY, points, 30);

        assertEquals(0, vo.streakDays());
        assertTrue(vo.broken());
        assertEquals(3, vo.brokenDays());
        assertTrue(vo.checkinHint().contains("已断卡 3 天"));
    }
}
