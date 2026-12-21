package com.yantuji.module.exam;

import com.yantuji.common.BusinessClock;
import com.yantuji.dailystats.DailyStatsService;
import com.yantuji.module.exam.dto.ExamDtos;
import com.yantuji.module.exam.entity.ExamBookEntity;
import com.yantuji.module.exam.mapper.ExamBookMapper;
import com.yantuji.module.exam.service.ExamBookService;
import com.yantuji.module.stats.service.DailyStatsAggregator;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExamBookServiceTest {

    private static final String USER = "u-1001";

    private static BusinessClock fixedClock() {
        return new BusinessClock(4, null) {
            @Override
            public LocalDate of(LocalDateTime moment, String userId) {
                return moment.toLocalDate();
            }

            @Override
            public int cutoverHour(String userId) {
                return 4;
            }
        };
    }

    private static ExamBookMapper mapper(List<ExamBookEntity> rows) {
        return (ExamBookMapper) Proxy.newProxyInstance(
                ExamBookServiceTest.class.getClassLoader(),
                new Class<?>[]{ExamBookMapper.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "selectOne" -> null;
                    case "selectList" -> new ArrayList<>(rows);
                    case "insert" -> {
                        ExamBookEntity entity = (ExamBookEntity) args[0];
                        entity.setId((long) rows.size() + 1);
                        rows.add(entity);
                        yield 1;
                    }
                    case "updateById", "deleteById" -> 1;
                    default -> null;
                });
    }

    @Test
    void createComputesRateAndFeedsDailyStats() {
        List<LocalDate> aggregated = new ArrayList<>();
        DailyStatsAggregator aggregator = new DailyStatsAggregator(null, null, null, fixedClock()) {
            @Override
            public DailyStatsService.Result aggregate(String userId, LocalDate bizDate) {
                aggregated.add(bizDate);
                return new DailyStatsService.Result(List.of(), null, null);
            }
        };
        ExamBookService service = new ExamBookService(mapper(new ArrayList<>()), aggregator, fixedClock());

        ExamDtos.ExamVO vo = service.create(USER, new ExamDtos.CreateRequest(
                "数学", "2026 考研数学模拟卷（一）", 98, 150,
                LocalDate.of(2026, 12, 2), null));

        assertEquals("2026 考研数学模拟卷（一）", vo.paperName());
        assertEquals(1, vo.seq());
        assertEquals(0.6533d, vo.rate(), 1e-9);
        assertEquals(LocalDate.of(2026, 12, 2), vo.examDate());
        assertEquals(LocalDateTime.of(2026, 12, 2, 9, 0), vo.examTime());
        assertEquals(List.of(LocalDate.of(2026, 12, 2)), aggregated);
    }

    @Test
    void rateValidationRejectsImpossibleScores() {
        assertEquals(1.0d, ExamBookService.rate(100, 100), 1e-9);
        assertEquals(0.7d, ExamBookService.rate(105, 150), 1e-9);
        assertThrows(RuntimeException.class, () -> ExamBookService.rate(101, 100));
        assertThrows(RuntimeException.class, () -> ExamBookService.rate(10, 0));
    }
}
