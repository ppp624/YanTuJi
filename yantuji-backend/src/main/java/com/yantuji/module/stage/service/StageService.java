package com.yantuji.module.stage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.module.diary.mapper.StudyDiaryMapper;
import com.yantuji.module.pomodoro.entity.PomodoroSessionEntity;
import com.yantuji.module.pomodoro.mapper.PomodoroSessionMapper;
import com.yantuji.module.stage.dto.StageDtos;
import com.yantuji.module.stage.entity.PlanStageEntity;
import com.yantuji.module.stage.mapper.PlanStageMapper;
import com.yantuji.module.todo.dto.TodoDtos;
import com.yantuji.module.todo.entity.TodoTaskEntity;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import com.yantuji.module.todo.service.TodoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
public class StageService {

    private static final Set<String> TYPES = Set.of("BASIC", "INTENSIVE", "SPRINT", "CUSTOM");
    private static final Set<String> STATUSES = Set.of("NOT_STARTED", "IN_PROGRESS", "DONE", "ABANDONED");

    private final PlanStageMapper mapper;
    private final TodoTaskMapper todoMapper;
    private final PomodoroSessionMapper pomodoroMapper;
    private final StudyDiaryMapper diaryMapper;
    private final TodoService todoService;
    private final BusinessClock clock;

    public StageService(PlanStageMapper mapper, TodoTaskMapper todoMapper,
                        PomodoroSessionMapper pomodoroMapper, StudyDiaryMapper diaryMapper,
                        TodoService todoService, BusinessClock clock) {
        this.mapper = mapper;
        this.todoMapper = todoMapper;
        this.pomodoroMapper = pomodoroMapper;
        this.diaryMapper = diaryMapper;
        this.todoService = todoService;
        this.clock = clock;
    }

    @Transactional
    public StageDtos.StageVO create(String userId, StageDtos.CreateRequest request) {
        String name = request.name() == null ? "" : request.name().trim();
        if (name.isEmpty()) {
            throw new BizException("阶段名称不能为空");
        }
        LocalDate start = request.startDate();
        LocalDate end = request.endDate();
        if (start == null || end == null || end.isBefore(start)) {
            throw new BizException("阶段起止日期不合法");
        }
        if (request.plannedMinutes() == null || request.plannedMinutes() <= 0) {
            throw new BizException("计划投入时长必须大于 0");
        }
        String type = normalize(request.type(), "CUSTOM", TYPES, "阶段类型");
        LocalDateTime now = LocalDateTime.now();
        PlanStageEntity entity = new PlanStageEntity();
        entity.setUserId(userId);
        entity.setName(name);
        entity.setType(type);
        entity.setStartDate(start);
        entity.setEndDate(end);
        entity.setPlannedMinutes(request.plannedMinutes());
        entity.setGoal(request.goal());
        entity.setStatus(initialStatus(userId, start, end));
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setDeleted(0);
        mapper.insert(entity);
        if ("IN_PROGRESS".equals(entity.getStatus())) {
            demoteOtherActive(userId, entity.getId());
        }
        return toVO(entity);
    }

    @Transactional
    public StageDtos.StageVO update(String userId, Long id, StageDtos.UpdateRequest request) {
        PlanStageEntity entity = owned(userId, id);
        if (request.name() != null && !request.name().isBlank()) {
            entity.setName(request.name().trim());
        }
        if (request.type() != null) {
            entity.setType(normalize(request.type(), "CUSTOM", TYPES, "阶段类型"));
        }
        LocalDate start = request.startDate() == null ? entity.getStartDate() : request.startDate();
        LocalDate end = request.endDate() == null ? entity.getEndDate() : request.endDate();
        if (end.isBefore(start)) {
            throw new BizException("阶段起止日期不合法");
        }
        entity.setStartDate(start);
        entity.setEndDate(end);
        if (request.plannedMinutes() != null) {
            if (request.plannedMinutes() <= 0) {
                throw new BizException("计划投入时长必须大于 0");
            }
            entity.setPlannedMinutes(request.plannedMinutes());
        }
        if (request.goal() != null) {
            entity.setGoal(request.goal());
        }
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        return toVO(entity);
    }

    @Transactional
    public StageDtos.StageVO setStatus(String userId, Long id, String status) {
        PlanStageEntity entity = owned(userId, id);
        entity.setStatus(normalize(status, null, STATUSES, "阶段状态"));
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        if ("IN_PROGRESS".equals(entity.getStatus())) {
            demoteOtherActive(userId, id);
        }
        return toVO(entity);
    }

    @Transactional
    public void delete(String userId, Long id) {
        PlanStageEntity entity = owned(userId, id);
        entity.setDeleted(1);
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
    }

    public List<StageDtos.StageVO> list(String userId) {
        return mapper.selectList(new LambdaQueryWrapper<PlanStageEntity>()
                        .eq(PlanStageEntity::getUserId, userId)
                        .eq(PlanStageEntity::getDeleted, 0)
                        .orderByAsc(PlanStageEntity::getStartDate)
                        .orderByAsc(PlanStageEntity::getId))
                .stream().map(this::toVO).toList();
    }

    public StageDtos.StageVO get(String userId, Long id) {
        return toVO(owned(userId, id));
    }

    public StageDtos.StageSummaryVO summary(String userId, Long id) {
        PlanStageEntity stage = owned(userId, id);
        List<TodoTaskEntity> todos = todoMapper.selectList(new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getStageId, id)
                .eq(TodoTaskEntity::getDeleted, 0));
        long seconds = pomodoroMapper.selectList(new LambdaQueryWrapper<PomodoroSessionEntity>()
                        .eq(PomodoroSessionEntity::getUserId, userId)
                        .eq(PomodoroSessionEntity::getStageId, id)
                        .in(PomodoroSessionEntity::getStatus, "DONE", "PARTIAL"))
                .stream().mapToLong(e -> e.getActualSeconds() == null ? 0L : e.getActualSeconds()).sum();
        Long diaries = diaryMapper.selectCount(new LambdaQueryWrapper<com.yantuji.module.diary.entity.StudyDiaryEntity>()
                .eq(com.yantuji.module.diary.entity.StudyDiaryEntity::getUserId, userId)
                .eq(com.yantuji.module.diary.entity.StudyDiaryEntity::getStageId, id)
                .eq(com.yantuji.module.diary.entity.StudyDiaryEntity::getDeleted, 0));
        List<String> recent = todos.stream()
                .filter(t -> "DONE".equals(t.getStatus()))
                .limit(5)
                .map(TodoTaskEntity::getTitle)
                .toList();
        return new StageDtos.StageSummaryVO(
                toVO(stage), todos.size(),
                (int) todos.stream().filter(t -> "DONE".equals(t.getStatus())).count(),
                seconds, diaries == null ? 0 : diaries.intValue(), recent);
    }

    @Transactional
    public List<TodoDtos.TodoVO> batchTodos(String userId, Long stageId, StageDtos.BatchTodoRequest request) {
        PlanStageEntity stage = owned(userId, stageId);
        int count = request.count() == null ? 0 : request.count();
        int minutes = request.minutesPerTask() == null ? 0 : request.minutesPerTask();
        if (count <= 0 || minutes <= 0) {
            throw new BizException("任务数量与单任务时长必须大于 0");
        }
        long invested = investedMinutes(userId, stageId);
        long remaining = Math.max(0L, stage.getPlannedMinutes() - invested);
        if ((long) count * minutes > remaining) {
            throw new BizException("生成任务总时长超出阶段剩余计划时长");
        }
        String subject = request.subject() == null || request.subject().isBlank()
                ? "未分类" : request.subject().trim();
        String priority = request.priority() == null || request.priority().isBlank()
                ? "MEDIUM" : request.priority().trim().toUpperCase();
        LocalDate today = clock.today(userId);
        LocalDate begin = today.isBefore(stage.getStartDate()) ? stage.getStartDate() : today;
        if (begin.isAfter(stage.getEndDate())) {
            begin = stage.getEndDate();
        }
        long days = Math.max(1L, ChronoUnit.DAYS.between(begin, stage.getEndDate()) + 1);
        List<TodoDtos.TodoVO> created = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            LocalDate date = begin.plusDays(i % days);
            created.add(todoService.create(userId, new TodoDtos.CreateRequest(
                    stage.getName() + " · " + subject + " 任务 " + (i + 1),
                    subject, date, stage.getEndDate(), priority, minutes,
                    "由阶段批量生成", stageId, "STAGE")));
        }
        return created;
    }

    private PlanStageEntity owned(String userId, Long id) {
        PlanStageEntity entity = mapper.selectById(id);
        if (entity == null || !userId.equals(entity.getUserId()) || entity.getDeleted() == 1) {
            throw new BizException("阶段不存在");
        }
        return entity;
    }

    private void demoteOtherActive(String userId, Long keepId) {
        mapper.selectList(new LambdaQueryWrapper<PlanStageEntity>()
                        .eq(PlanStageEntity::getUserId, userId)
                        .eq(PlanStageEntity::getStatus, "IN_PROGRESS")
                        .eq(PlanStageEntity::getDeleted, 0)
                        .ne(PlanStageEntity::getId, keepId))
                .forEach(other -> {
                    other.setStatus("NOT_STARTED");
                    other.setUpdatedAt(LocalDateTime.now());
                    mapper.updateById(other);
                });
    }

    private String initialStatus(String userId, LocalDate start, LocalDate end) {
        LocalDate today = clock.today(userId);
        if (today.isBefore(start)) {
            return "NOT_STARTED";
        }
        return today.isAfter(end) ? "DONE" : "IN_PROGRESS";
    }

    private long investedMinutes(String userId, Long stageId) {
        return pomodoroMapper.selectList(new LambdaQueryWrapper<PomodoroSessionEntity>()
                        .eq(PomodoroSessionEntity::getUserId, userId)
                        .eq(PomodoroSessionEntity::getStageId, stageId)
                        .in(PomodoroSessionEntity::getStatus, "DONE", "PARTIAL"))
                .stream().mapToLong(e -> e.getActualSeconds() == null ? 0L : e.getActualSeconds()).sum() / 60;
    }

    private StageDtos.StageVO toVO(PlanStageEntity e) {
        LocalDate today = clock.today(e.getUserId());
        long invested = investedMinutes(e.getUserId(), e.getId());
        long totalDays = Math.max(1L, ChronoUnit.DAYS.between(e.getStartDate(), e.getEndDate()) + 1);
        long elapsed = ChronoUnit.DAYS.between(e.getStartDate(), today) + 1;
        elapsed = Math.max(0L, Math.min(elapsed, totalDays));
        long daysLeft = Math.max(0L, ChronoUnit.DAYS.between(today, e.getEndDate()));
        double timeProgress = round((double) elapsed / totalDays);
        double investProgress = round((double) invested / Math.max(1, e.getPlannedMinutes()));
        double deviation = round(investProgress - timeProgress);
        long remaining = Math.max(0L, e.getPlannedMinutes() - invested);
        long daily = daysLeft == 0 ? 0 : remaining / daysLeft;
        return new StageDtos.StageVO(
                e.getId(), e.getName(), e.getType(), e.getStartDate(), e.getEndDate(),
                e.getPlannedMinutes(), e.getGoal(), e.getStatus(), invested,
                timeProgress, investProgress, deviation, daily, daysLeft);
    }

    private static double round(double value) {
        return Math.round(value * 100d) / 100d;
    }

    private static String normalize(String value, String fallback, Set<String> allowed, String label) {
        if (value == null || value.isBlank()) {
            if (fallback == null) {
                throw new BizException(label + "不能为空");
            }
            return fallback;
        }
        String upper = value.trim().toUpperCase();
        if (!allowed.contains(upper)) {
            throw new BizException("不支持的" + label + ": " + value);
        }
        return upper;
    }
}
