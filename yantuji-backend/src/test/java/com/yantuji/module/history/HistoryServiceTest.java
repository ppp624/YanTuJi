package com.yantuji.module.history;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.yantuji.common.BizException;
import com.yantuji.module.history.dto.HistoryDtos;
import com.yantuji.module.history.entity.HistoryEntity;
import com.yantuji.module.history.mapper.HistoryMapper;
import com.yantuji.module.history.service.HistoryService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoryServiceTest {

    private static final String USER = "u-1001";

    @BeforeAll
    static void initLambdaCache() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.addMapper(HistoryMapper.class);
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(configuration, HistoryMapper.class.getName()),
                HistoryEntity.class);
    }

    private static HistoryEntity entity(long id, String userId, LocalDate studyDate,
                                        String severity, String ruleCode) {
        HistoryEntity e = new HistoryEntity();
        e.setId(id);
        e.setUserId(userId);
        e.setRuleCode(ruleCode);
        e.setStudyDate(studyDate);
        e.setScopeKey("SUBJECT|数学");
        e.setSeverity(severity);
        e.setMessage("连续 3 天未完成任务");
        e.setEvidenceJson("{\"window_days\":3}");
        e.setGeneratedAt(LocalDateTime.of(2026, 12, 18, 4, 40));
        return e;
    }

    private static HistoryMapper mapper(long count, List<HistoryEntity> rows,
                                        Map<Long, HistoryEntity> byId, List<Object> wrappers) {
        return (HistoryMapper) Proxy.newProxyInstance(
                HistoryServiceTest.class.getClassLoader(),
                new Class<?>[]{HistoryMapper.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "selectCount" -> {
                        wrappers.add(args[0]);
                        yield count;
                    }
                    case "selectList" -> {
                        wrappers.add(args[0]);
                        yield new ArrayList<>(rows);
                    }
                    case "selectById" -> byId.get(args[0]);
                    default -> null;
                });
    }

    private static String sql(Object wrapper) {
        return ((LambdaQueryWrapper<?>) wrapper).getSqlSegment();
    }

    @Test
    void listFiltersByCurrentUserAndAppliesPaging() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 18);
        List<Object> wrappers = new ArrayList<>();
        HistoryMapper mapper = mapper(2,
                List.of(entity(11, USER, to, "WARN", "TASK_STREAK")), Map.of(), wrappers);
        HistoryService service = new HistoryService(mapper);

        HistoryDtos.HistoryPage page = service.list(USER, new HistoryDtos.HistoryQuery(
                from, to, "warn", "task_streak", 2, 1));

        assertEquals(2, page.total());
        assertEquals(2, page.page());
        assertEquals(1, page.size());
        assertEquals(1, page.items().size());
        assertEquals(11L, page.items().get(0).id());
        assertEquals("SUBJECT|数学", page.items().get(0).scopeKey());

        String countSql = sql(wrappers.get(0));
        assertTrue(countSql.contains("user_id"), countSql);
        assertTrue(countSql.contains("study_date >="), countSql);
        assertTrue(countSql.contains("study_date <="), countSql);
        assertTrue(countSql.contains("severity"), countSql);
        assertTrue(countSql.contains("rule_code"), countSql);

        String listSql = sql(wrappers.get(1));
        assertTrue(listSql.contains("ORDER BY generated_at DESC"), listSql);
        assertTrue(listSql.contains("LIMIT 1, 1"), listSql);
    }

    @Test
    void emptyResultSkipsDetailQueryAndNormalizesPaging() {
        List<Object> wrappers = new ArrayList<>();
        HistoryService service = new HistoryService(mapper(0, List.of(), Map.of(), wrappers));

        HistoryDtos.HistoryPage page = service.list(USER, new HistoryDtos.HistoryQuery(
                null, null, null, null, 0, 500));

        assertEquals(1, page.page());
        assertEquals(100, page.size());
        assertEquals(0, page.total());
        assertTrue(page.items().isEmpty());
        assertEquals(1, wrappers.size());
    }

    @Test
    void detailIsScopedToCurrentUser() {
        Map<Long, HistoryEntity> byId = Map.of(
                1L, entity(1, USER, LocalDate.of(2026, 12, 18), "INFO", "STUDY_TIME_LOW"),
                2L, entity(2, "u-2002", LocalDate.of(2026, 12, 18), "WARN", "TASK_STREAK"));
        HistoryService service = new HistoryService(mapper(0, List.of(), byId, new ArrayList<>()));

        HistoryDtos.HistoryVO own = service.detail(USER, 1L);
        assertEquals(1L, own.id());
        assertEquals("STUDY_TIME_LOW", own.ruleCode());
        assertEquals("{\"window_days\":3}", own.evidenceJson());
        assertThrows(BizException.class, () -> service.detail(USER, 2L));
        assertThrows(BizException.class, () -> service.detail(USER, 999L));
    }
}
