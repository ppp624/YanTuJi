package com.yantuji.module.stats;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.module.error.mapper.ErrorBookMapper;
import com.yantuji.module.exam.entity.ExamBookEntity;
import com.yantuji.module.exam.mapper.ExamBookMapper;
import com.yantuji.module.pomodoro.entity.PomodoroSessionEntity;
import com.yantuji.module.pomodoro.mapper.PomodoroSessionMapper;
import com.yantuji.module.stats.dto.StatsDtos;
import com.yantuji.module.stats.service.AchievementService;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 成就从已有数据计算：连续打卡、模考进步、错题清理与任务完成均按业务日口径。 */
class AchievementServiceTest {

    private static final String USER = "u-achievement";

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static BusinessClock clock() {
        UserEntity user = new UserEntity();
        user.setId(USER);
        user.setCutoverHour(0);
        UserMapper mapper = proxy(UserMapper.class,
                (p, method, args) -> "selectById".equals(method.getName()) ? user : null);
        return new BusinessClock(0, mapper);
    }

    private static PomodoroSessionMapper sessionMapper(List<PomodoroSessionEntity> sessions) {
        return proxy(PomodoroSessionMapper.class,
                (p, method, args) -> "selectList".equals(method.getName()) ? sessions : null);
    }

    private static ExamBookMapper examMapper(List<ExamBookEntity> exams) {
        return proxy(ExamBookMapper.class,
                (p, method, args) -> "selectList".equals(method.getName()) ? exams : null);
    }

    private static ErrorBookMapper errorMapper(long cleared) {
        return proxy(ErrorBookMapper.class, (p, method, args) ->
                "selectCount".equals(method.getName()) ? cleared : null);
    }

    private static TodoTaskMapper todoMapper(long done) {
        return proxy(TodoTaskMapper.class, (p, method, args) ->
                "selectCount".equals(method.getName()) ? done : null);
    }

    private static PomodoroSessionEntity session(LocalDateTime start) {
        PomodoroSessionEntity session = new PomodoroSessionEntity();
        session.setUserId(USER);
        session.setSubject("数学");
        session.setStartTime(start);
        session.setActualSeconds(1500L);
        session.setStatus("DONE");
        session.setDeleted(0);
        return session;
    }

    private static ExamBookEntity exam(int score, int fullScore) {
        ExamBookEntity exam = new ExamBookEntity();
        exam.setUserId(USER);
        exam.setSubject("数学");
        exam.setScore(score);
        exam.setFullScore(fullScore);
        exam.setExamTime(LocalDateTime.now().minusDays(1));
        return exam;
    }

    private static AchievementService service(List<PomodoroSessionEntity> sessions,
                                              List<ExamBookEntity> exams,
                                              long cleared, long done) {
        return new AchievementService(sessionMapper(sessions), examMapper(exams),
                errorMapper(cleared), todoMapper(done), clock());
    }

    private static Map<String, StatsDtos.AchievementVO> byCode(
            List<StatsDtos.AchievementVO> badges) {
        return badges.stream().collect(Collectors.toMap(
                StatsDtos.AchievementVO::code, Function.identity()));
    }

    @Test
    void achievementsUnlockFromExistingData() {
        LocalDate today = LocalDate.now();
        List<PomodoroSessionEntity> sessions = new ArrayList<>();
        for (int hour = 12; hour < 16; hour++) {
            sessions.add(session(today.atTime(hour, 0)));
        }
        for (int day = 1; day < 7; day++) {
            sessions.add(session(today.atTime(12, 0).minusDays(day)));
        }

        Map<String, StatsDtos.AchievementVO> badges = byCode(service(
                sessions, List.of(exam(75, 100), exam(90, 100)), 12, 2).list(USER));

        assertEquals(5, badges.size());
        assertTrue(badges.get("streak_7").unlocked());
        assertEquals(7, badges.get("streak_7").current());
        assertTrue(badges.get("exam_progress").unlocked());
        assertTrue(badges.get("error_cleanup").unlocked());
        assertTrue(badges.get("first_task").unlocked());
        assertTrue(badges.get("focus_rhythm").unlocked());
        assertEquals(4, badges.get("focus_rhythm").current());
    }

    @Test
    void singleExamDoesNotUnlockProgress() {
        Map<String, StatsDtos.AchievementVO> badges = byCode(
                service(List.of(), List.of(exam(90, 100)), 0, 0).list(USER));

        assertFalse(badges.get("exam_progress").unlocked());
        assertEquals(0, badges.get("exam_progress").current());
    }

    @Test
    void emptyDataLeavesAllBadgesLocked() {
        Map<String, StatsDtos.AchievementVO> badges =
                byCode(service(List.of(), List.of(), 0, 0).list(USER));

        assertTrue(badges.values().stream().noneMatch(StatsDtos.AchievementVO::unlocked));
        assertEquals(0, badges.get("exam_progress").current());
        assertFalse(badges.get("streak_7").unlocked());
    }

    @Test
    void evaluateCapsProgressAtTarget() {
        List<StatsDtos.AchievementVO> badges = AchievementService.evaluate(20, 9, 1d, 0d, 99, 30);

        assertTrue(badges.stream().allMatch(StatsDtos.AchievementVO::unlocked));
        assertTrue(badges.stream().allMatch(b -> b.current() == b.target()));
    }
}
