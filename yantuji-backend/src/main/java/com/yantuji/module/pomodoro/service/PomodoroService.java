package com.yantuji.module.pomodoro.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.module.pomodoro.dto.PomodoroDtos;
import com.yantuji.module.pomodoro.entity.PomodoroSessionEntity;
import com.yantuji.module.pomodoro.mapper.PomodoroSessionMapper;
import com.yantuji.module.todo.entity.TodoTaskEntity;
import com.yantuji.module.todo.service.TodoService;
import com.yantuji.module.user.entity.UserEntity;
import com.yantuji.module.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class PomodoroService {

    private static final long ZOMBIE_LIMIT_SECONDS = 4 * 3600L;
    private static final double ANOMALY_FACTOR = 1.5d;

    private final PomodoroSessionMapper mapper;
    private final UserService userService;
    private final TodoService todoService;
    private final BusinessClock clock;

    public PomodoroService(PomodoroSessionMapper mapper, UserService userService,
                           TodoService todoService, BusinessClock clock) {
        this.mapper = mapper;
        this.userService = userService;
        this.todoService = todoService;
        this.clock = clock;
    }

    public PomodoroDtos.ConfigVO config(String userId) {
        UserEntity user = userService.requireUser(userId);
        return new PomodoroDtos.ConfigVO(
                user.getPomodoroMinutes(), user.getShortBreakMinutes(),
                user.getLongBreakMinutes(), user.getLongBreakCycle());
    }

    @Transactional
    public PomodoroDtos.ConfigVO updateConfig(String userId, PomodoroDtos.ConfigRequest request) {
        UserEntity user = userService.requireUser(userId);
        if (request.pomodoroMinutes() != null) {
            requirePositive(request.pomodoroMinutes(), "专注时长");
            user.setPomodoroMinutes(request.pomodoroMinutes());
        }
        if (request.shortBreakMinutes() != null) {
            requirePositive(request.shortBreakMinutes(), "短休息时长");
            user.setShortBreakMinutes(request.shortBreakMinutes());
        }
        if (request.longBreakMinutes() != null) {
            requirePositive(request.longBreakMinutes(), "长休息时长");
            user.setLongBreakMinutes(request.longBreakMinutes());
        }
        if (request.longBreakCycle() != null) {
            requirePositive(request.longBreakCycle(), "长休息周期");
            user.setLongBreakCycle(request.longBreakCycle());
        }
        user.setUpdatedAt(LocalDateTime.now());
        userService.save(user);
        return config(userId);
    }

    @Transactional
    public PomodoroDtos.SessionVO start(String userId, PomodoroDtos.StartRequest request) {
        closeZombies(userId);
        if (current(userId) != null) {
            throw new BizException("已有一个进行中的番茄，请先结束或放弃");
        }
        UserEntity user = userService.requireUser(userId);
        String subject = request.subject() == null || request.subject().isBlank()
                ? "未分类" : request.subject().trim();
        Long stageId = null;
        if (request.taskId() != null) {
            TodoTaskEntity task = todoService.owned(userId, request.taskId());
            stageId = task.getStageId();
        }
        Integer minutes = request.plannedMinutes() != null
                ? request.plannedMinutes()
                : user.getPomodoroMinutes();
        if (minutes == null) {
            minutes = 25;
        }
        requirePositive(minutes, "计划时长");
        if (minutes > 180) {
            throw new BizException("计划时长不能超过 180 分钟");
        }

        LocalDateTime now = LocalDateTime.now();
        PomodoroSessionEntity entity = new PomodoroSessionEntity();
        entity.setUserId(userId);
        entity.setSubject(subject);
        entity.setTaskId(request.taskId());
        entity.setStageId(stageId);
        entity.setStartTime(now);
        entity.setPlannedSeconds(minutes * 60L);
        entity.setActualSeconds(0L);
        entity.setPauseSeconds(0L);
        entity.setStatus("RUNNING");
        entity.setAnomaly(0);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setDeleted(0);
        mapper.insert(entity);
        return toVO(entity);
    }

    @Transactional
    public PomodoroDtos.SessionVO pause(String userId, Long id) {
        PomodoroSessionEntity entity = runningOwned(userId, id);
        if (!"RUNNING".equals(entity.getStatus())) {
            throw new BizException("只有进行中的番茄可以暂停");
        }
        entity.setStatus("PAUSED");
        entity.setPauseStartedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        return toVO(entity);
    }

    @Transactional
    public PomodoroDtos.SessionVO resume(String userId, Long id) {
        PomodoroSessionEntity entity = runningOwned(userId, id);
        if (!"PAUSED".equals(entity.getStatus())) {
            throw new BizException("只有已暂停的番茄可以继续");
        }
        LocalDateTime now = LocalDateTime.now();
        if (entity.getPauseStartedAt() != null) {
            long paused = secondsBetween(entity.getPauseStartedAt(), now);
            entity.setPauseSeconds((entity.getPauseSeconds() == null ? 0L : entity.getPauseSeconds()) + paused);
            entity.setPauseStartedAt(null);
        }
        entity.setStatus("RUNNING");
        entity.setUpdatedAt(now);
        mapper.updateById(entity);
        return toVO(entity);
    }

    @Transactional
    public PomodoroDtos.SessionVO finish(String userId, Long id) {
        PomodoroSessionEntity entity = runningOwned(userId, id);
        LocalDateTime now = LocalDateTime.now();
        long pauseSeconds = entity.getPauseSeconds() == null ? 0L : entity.getPauseSeconds();
        if ("PAUSED".equals(entity.getStatus()) && entity.getPauseStartedAt() != null) {
            pauseSeconds += secondsBetween(entity.getPauseStartedAt(), now);
            entity.setPauseStartedAt(null);
        }
        long raw = secondsBetween(entity.getStartTime(), now) - pauseSeconds;
        long cap = Math.round((entity.getPlannedSeconds() == null ? 0L : entity.getPlannedSeconds()) * ANOMALY_FACTOR);
        boolean anomaly = cap > 0 && raw > cap;
        long actual = Math.max(0L, anomaly ? cap : raw);
        entity.setPauseSeconds(pauseSeconds);
        entity.setActualSeconds(actual);
        entity.setEndTime(now);
        entity.setAnomaly(anomaly ? 1 : 0);
        entity.setStatus(actual >= entity.getPlannedSeconds() ? "DONE" : "PARTIAL");
        entity.setUpdatedAt(now);
        mapper.updateById(entity);
        syncTaskStatus(userId, entity);
        return toVO(entity);
    }

    @Transactional
    public PomodoroDtos.SessionVO abandon(String userId, Long id) {
        PomodoroSessionEntity entity = runningOwned(userId, id);
        LocalDateTime now = LocalDateTime.now();
        long pauseSeconds = entity.getPauseSeconds() == null ? 0L : entity.getPauseSeconds();
        if ("PAUSED".equals(entity.getStatus()) && entity.getPauseStartedAt() != null) {
            pauseSeconds += secondsBetween(entity.getPauseStartedAt(), now);
        }
        entity.setPauseSeconds(pauseSeconds);
        entity.setPauseStartedAt(null);
        entity.setActualSeconds(0L);
        entity.setEndTime(now);
        entity.setStatus("ABANDONED");
        entity.setUpdatedAt(now);
        mapper.updateById(entity);
        if (entity.getTaskId() != null) {
            try {
                todoService.setStatus(userId, entity.getTaskId(), "TODO");
            } catch (RuntimeException ignored) {
                // 任务可能已被删除，放弃计时不因此失败
            }
        }
        return toVO(entity);
    }

    public PomodoroDtos.SessionVO running(String userId) {
        PomodoroSessionEntity entity = current(userId);
        return entity == null ? null : toVO(entity);
    }

    public List<PomodoroDtos.SessionVO> sessions(String userId, LocalDate from, LocalDate to) {
        int cutover = clock.cutoverHour(userId);
        LocalDateTime fromTime = from == null ? null : from.atStartOfDay().plusHours(cutover);
        LocalDateTime toTime = to == null ? null : to.plusDays(1).atStartOfDay().plusHours(cutover);
        return mapper.selectList(new LambdaQueryWrapper<PomodoroSessionEntity>()
                        .eq(PomodoroSessionEntity::getUserId, userId)
                        .eq(PomodoroSessionEntity::getDeleted, 0)
                        .ge(fromTime != null, PomodoroSessionEntity::getStartTime, fromTime)
                        .lt(toTime != null, PomodoroSessionEntity::getStartTime, toTime)
                        .orderByDesc(PomodoroSessionEntity::getStartTime))
                .stream().map(this::toVO).toList();
    }

    public PomodoroDtos.BoardVO board(String userId) {
        List<PomodoroSessionEntity> all = mapper.selectList(new LambdaQueryWrapper<PomodoroSessionEntity>()
                .eq(PomodoroSessionEntity::getUserId, userId)
                .eq(PomodoroSessionEntity::getDeleted, 0));
        LocalDate today = clock.today(userId);
        LocalDate weekStart = today.minusDays(6);
        LocalDate monthStart = today.withDayOfMonth(1);

        long todaySeconds = 0L;
        long weekSeconds = 0L;
        long monthSeconds = 0L;
        int effective = 0;
        long effectiveSeconds = 0L;
        List<PomodoroDtos.DailyPoint> points = new ArrayList<>();

        for (int i = 6; i >= 0; i--) {
            points.add(new PomodoroDtos.DailyPoint(today.minusDays(i), 0L, 0));
        }
        for (PomodoroSessionEntity e : all) {
            if (e.getStartTime() == null) {
                continue;
            }
            LocalDate date = clock.of(e.getStartTime(), userId);
            long seconds = e.getActualSeconds() == null ? 0L : e.getActualSeconds();
            if ("DONE".equals(e.getStatus()) || "PARTIAL".equals(e.getStatus())) {
                if (today.equals(date)) {
                    todaySeconds += seconds;
                }
                if (!date.isBefore(weekStart) && !date.isAfter(today)) {
                    weekSeconds += seconds;
                }
                if (!date.isBefore(monthStart) && !date.isAfter(today)) {
                    monthSeconds += seconds;
                }
                effectiveSeconds += seconds;
                if ("DONE".equals(e.getStatus())) {
                    effective++;
                }
                for (PomodoroDtos.DailyPoint point : points) {
                    if (point.date().equals(date)) {
                        points.set(points.indexOf(point), new PomodoroDtos.DailyPoint(
                                date, point.seconds() + seconds, point.count() + 1));
                        break;
                    }
                }
            }
        }
        int counted = (int) points.stream().filter(p -> p.count() > 0).count();
        return new PomodoroDtos.BoardVO(
                todaySeconds, weekSeconds, monthSeconds, effective,
                counted == 0 ? 0L : effectiveSeconds / counted,
                points, all.size());
    }

    private void closeZombies(String userId) {
        LocalDateTime limit = LocalDateTime.now().minusSeconds(ZOMBIE_LIMIT_SECONDS);
        List<PomodoroSessionEntity> zombies = mapper.selectList(new LambdaQueryWrapper<PomodoroSessionEntity>()
                .eq(PomodoroSessionEntity::getUserId, userId)
                .in(PomodoroSessionEntity::getStatus, "RUNNING", "PAUSED")
                .lt(PomodoroSessionEntity::getStartTime, limit));
        for (PomodoroSessionEntity entity : zombies) {
            entity.setStatus("ANOMALY");
            entity.setAnomaly(1);
            entity.setActualSeconds(0L);
            entity.setEndTime(LocalDateTime.now());
            entity.setUpdatedAt(LocalDateTime.now());
            mapper.updateById(entity);
        }
    }

    private PomodoroSessionEntity current(String userId) {
        return mapper.selectOne(new LambdaQueryWrapper<PomodoroSessionEntity>()
                .eq(PomodoroSessionEntity::getUserId, userId)
                .in(PomodoroSessionEntity::getStatus, "RUNNING", "PAUSED")
                .orderByDesc(PomodoroSessionEntity::getStartTime)
                .last("limit 1"));
    }

    private PomodoroSessionEntity runningOwned(String userId, Long id) {
        PomodoroSessionEntity entity = mapper.selectById(id);
        if (entity == null || !userId.equals(entity.getUserId()) || entity.getDeleted() == 1) {
            throw new BizException("番茄记录不存在");
        }
        return entity;
    }

    private void syncTaskStatus(String userId, PomodoroSessionEntity entity) {
        if (entity.getTaskId() == null) {
            return;
        }
        try {
            todoService.setStatus(userId, entity.getTaskId(),
                    "DONE".equals(entity.getStatus()) ? "DONE" : "DOING");
        } catch (RuntimeException ignored) {
            // 任务已删除时不影响番茄记录落库
        }
    }

    private static long secondsBetween(LocalDateTime from, LocalDateTime to) {
        return Math.max(0L, Duration.between(from, to).getSeconds());
    }

    private static void requirePositive(int value, String label) {
        if (value <= 0) {
            throw new BizException(label + "必须大于 0");
        }
    }

    private PomodoroDtos.SessionVO toVO(PomodoroSessionEntity e) {
        return new PomodoroDtos.SessionVO(
                e.getId(), e.getSubject(), e.getTaskId(), e.getStageId(),
                e.getStartTime(), e.getEndTime(), e.getPlannedSeconds(), e.getActualSeconds(),
                e.getPauseSeconds(), e.getStatus(), e.getAnomaly(),
                e.getStartTime() == null ? null : clock.of(e.getStartTime(), e.getUserId()));
    }
}
