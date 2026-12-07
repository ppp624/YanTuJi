package com.yantuji.module.todo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.module.todo.dto.TodoDtos;
import com.yantuji.module.todo.entity.TodoTaskEntity;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class TodoService {

    private static final Set<String> STATUSES = Set.of("TODO", "DOING", "DONE", "DELAYED", "ABANDONED");
    private static final Set<String> PRIORITIES = Set.of("HIGH", "MEDIUM", "LOW");
    private static final Set<String> SOURCES = Set.of("MANUAL", "STAGE", "ERROR", "EXAM", "DIAGNOSE");

    private final TodoTaskMapper mapper;
    private final BusinessClock clock;

    public TodoService(TodoTaskMapper mapper, BusinessClock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public TodoDtos.TodoVO create(String userId, TodoDtos.CreateRequest request) {
        String title = request.title() == null ? "" : request.title().trim();
        if (title.isEmpty()) {
            throw new BizException("任务名称不能为空");
        }
        String priority = normalize(request.priority(), "MEDIUM", PRIORITIES, "优先级");
        String source = normalize(request.source(), "MANUAL", SOURCES, "任务来源");
        String subject = request.subject() == null || request.subject().isBlank()
                ? "未分类" : request.subject().trim();

        TodoTaskEntity entity = new TodoTaskEntity();
        entity.setUserId(userId);
        entity.setTitle(title);
        entity.setSubject(subject);
        entity.setStudyDate(request.studyDate() == null ? clock.today(userId) : request.studyDate());
        entity.setDueDate(request.dueDate());
        entity.setPriority(priority);
        entity.setEstimatedMinutes(request.estimatedMinutes());
        entity.setNote(request.note());
        entity.setStatus("TODO");
        entity.setStageId(request.stageId());
        entity.setSource(source);
        entity.setSortOrder(nextSortOrder(userId));
        entity.setCreatedAt(java.time.LocalDateTime.now());
        entity.setUpdatedAt(entity.getCreatedAt());
        entity.setDeleted(0);
        mapper.insert(entity);
        return toVO(entity);
    }

    /** 诊断结果生成复盘任务：同一 ruleCode + scopeKey + studyDate 只生成一次。 */
    @Transactional
    public TodoDtos.TodoVO createFromDiagnose(String userId, TodoDtos.DiagnoseRequest request) {
        LocalDate studyDate = request.studyDate() == null ? clock.today(userId) : request.studyDate();
        String ruleId = diagnoseRuleId(request.ruleCode(), request.scopeKey(), studyDate);
        TodoTaskEntity existing = mapper.selectOne(new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getRuleId, ruleId)
                .eq(TodoTaskEntity::getDeleted, 0)
                .last("limit 1"));
        if (existing != null) {
            return toVO(existing);
        }

        String title = "复盘：" + request.message();
        if (title.length() > 128) {
            title = title.substring(0, 128);
        }
        TodoTaskEntity entity = new TodoTaskEntity();
        entity.setUserId(userId);
        entity.setTitle(title);
        entity.setSubject(subjectFromScope(request.subject(), request.scopeKey()));
        entity.setStudyDate(studyDate);
        entity.setDueDate(studyDate);
        entity.setPriority(priorityFromSeverity(request.severity()));
        entity.setEstimatedMinutes(request.estimatedMinutes() == null ? 30 : request.estimatedMinutes());
        entity.setNote(request.ruleCode() + " | " + request.scopeKey());
        entity.setStatus("TODO");
        entity.setSource("DIAGNOSE");
        entity.setRuleId(ruleId);
        entity.setSortOrder(nextSortOrder(userId));
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(entity.getCreatedAt());
        entity.setDeleted(0);
        mapper.insert(entity);
        return toVO(entity);
    }

    public static String diagnoseRuleId(String ruleCode, String scopeKey, LocalDate studyDate) {
        String seed = ruleCode + "|" + (scopeKey == null ? "" : scopeKey) + "|" + studyDate;
        return "DIAGNOSE|" + UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }

    private static String subjectFromScope(String subject, String scopeKey) {
        if (subject != null && !subject.isBlank()) {
            return subject.trim();
        }
        if (scopeKey == null || scopeKey.isBlank()) {
            return "未分类";
        }
        String first = scopeKey.split("\\|", 2)[0].trim();
        return first.isEmpty() ? "未分类" : first;
    }

    private static String priorityFromSeverity(String severity) {
        return "ERROR".equalsIgnoreCase(severity) ? "HIGH"
                : "INFO".equalsIgnoreCase(severity) ? "LOW" : "MEDIUM";
    }

    @Transactional
    public TodoDtos.TodoVO update(String userId, Long id, TodoDtos.UpdateRequest request) {
        TodoTaskEntity entity = owned(userId, id);
        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new BizException("任务名称不能为空");
            }
            entity.setTitle(request.title().trim());
        }
        if (request.subject() != null && !request.subject().isBlank()) {
            entity.setSubject(request.subject().trim());
        }
        if (request.studyDate() != null) {
            entity.setStudyDate(request.studyDate());
        }
        if (request.dueDate() != null) {
            entity.setDueDate(request.dueDate());
        }
        if (request.priority() != null) {
            entity.setPriority(normalize(request.priority(), "MEDIUM", PRIORITIES, "优先级"));
        }
        if (request.estimatedMinutes() != null) {
            entity.setEstimatedMinutes(request.estimatedMinutes());
        }
        if (request.note() != null) {
            entity.setNote(request.note());
        }
        if (request.stageId() != null) {
            entity.setStageId(request.stageId());
        }
        entity.setUpdatedAt(java.time.LocalDateTime.now());
        mapper.updateById(entity);
        return toVO(entity);
    }

    @Transactional
    public void delete(String userId, Long id) {
        TodoTaskEntity entity = owned(userId, id);
        entity.setDeleted(1);
        entity.setUpdatedAt(java.time.LocalDateTime.now());
        mapper.updateById(entity);
    }

    @Transactional
    public TodoDtos.TodoVO setStatus(String userId, Long id, String status) {
        TodoTaskEntity entity = owned(userId, id);
        entity.setStatus(normalize(status, null, STATUSES, "任务状态"));
        entity.setUpdatedAt(java.time.LocalDateTime.now());
        mapper.updateById(entity);
        return toVO(entity);
    }

    @Transactional
    public int batchStatus(String userId, List<Long> ids, String status) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("请至少选择一条任务");
        }
        String target = normalize(status, null, STATUSES, "任务状态");
        int changed = 0;
        for (Long id : ids) {
            TodoTaskEntity entity = mapper.selectById(id);
            if (entity != null && userId.equals(entity.getUserId()) && entity.getDeleted() == 0) {
                entity.setStatus(target);
                entity.setUpdatedAt(java.time.LocalDateTime.now());
                mapper.updateById(entity);
                changed++;
            }
        }
        return changed;
    }

    @Transactional
    public void batchDelete(String userId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("请至少选择一条任务");
        }
        for (Long id : ids) {
            TodoTaskEntity entity = mapper.selectById(id);
            if (entity != null && userId.equals(entity.getUserId()) && entity.getDeleted() == 0) {
                entity.setDeleted(1);
                mapper.updateById(entity);
            }
        }
    }

    @Transactional
    public void move(String userId, Long id, String direction) {
        List<TodoTaskEntity> tasks = mapper.selectList(new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getDeleted, 0)
                .orderByAsc(TodoTaskEntity::getSortOrder)
                .orderByAsc(TodoTaskEntity::getId));
        int index = -1;
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId().equals(id)) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new BizException("任务不存在");
        }
        int target = "up".equalsIgnoreCase(direction) ? index - 1 : "down".equalsIgnoreCase(direction) ? index + 1 : -1;
        if (target < 0 || target >= tasks.size()) {
            return;
        }
        TodoTaskEntity a = tasks.get(index);
        TodoTaskEntity b = tasks.get(target);
        Integer order = a.getSortOrder();
        a.setSortOrder(b.getSortOrder());
        b.setSortOrder(order);
        mapper.updateById(a);
        mapper.updateById(b);
    }

    public List<TodoDtos.TodoVO> list(String userId, LocalDate studyDate, LocalDate from, LocalDate to,
                                      String subject, String status, String priority, String source, Long stageId) {
        LambdaQueryWrapper<TodoTaskEntity> q = new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getDeleted, 0)
                .eq(studyDate != null, TodoTaskEntity::getStudyDate, studyDate)
                .ge(from != null, TodoTaskEntity::getStudyDate, from)
                .le(to != null, TodoTaskEntity::getStudyDate, to)
                .eq(subject != null && !subject.isBlank(), TodoTaskEntity::getSubject, subject)
                .eq(status != null && !status.isBlank(), TodoTaskEntity::getStatus, status)
                .eq(priority != null && !priority.isBlank(), TodoTaskEntity::getPriority, priority)
                .eq(source != null && !source.isBlank(), TodoTaskEntity::getSource, source)
                .eq(stageId != null, TodoTaskEntity::getStageId, stageId)
                .orderByAsc(TodoTaskEntity::getSortOrder)
                .orderByAsc(TodoTaskEntity::getId);
        return mapper.selectList(q).stream().map(TodoService::toVO).toList();
    }

    public TodoDtos.TodoStats stats(String userId) {
        LocalDate today = clock.today(userId);
        List<TodoTaskEntity> all = mapper.selectList(new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getDeleted, 0));

        List<TodoDtos.DailyPoint> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            List<TodoTaskEntity> day = all.stream().filter(t -> date.equals(t.getStudyDate())).toList();
            trend.add(new TodoDtos.DailyPoint(date, day.size(), (int) day.stream()
                    .filter(t -> "DONE".equals(t.getStatus())).count()));
        }
        Map<String, Integer> shares = new LinkedHashMap<>();
        all.stream().filter(t -> today.equals(t.getStudyDate()))
                .forEach(t -> shares.merge(t.getSubject(), 1, Integer::sum));
        int todayTotal = all.stream().filter(t -> today.equals(t.getStudyDate())).count() > 0
                ? (int) all.stream().filter(t -> today.equals(t.getStudyDate())).count() : 0;
        int todayDone = (int) all.stream()
                .filter(t -> today.equals(t.getStudyDate()) && "DONE".equals(t.getStatus())).count();

        return new TodoDtos.TodoStats(
                todayTotal, todayDone,
                todayTotal == 0 ? 0d : Math.round(todayDone * 10000d / todayTotal) / 100d,
                trend,
                shares.entrySet().stream()
                        .map(e -> new TodoDtos.SubjectShare(e.getKey(), e.getValue()))
                        .sorted(Comparator.comparingInt(TodoDtos.SubjectShare::count).reversed())
                        .toList());
    }

    public TodoTaskEntity owned(String userId, Long id) {
        TodoTaskEntity entity = mapper.selectById(id);
        if (entity == null || !userId.equals(entity.getUserId()) || entity.getDeleted() == 1) {
            throw new BizException("任务不存在");
        }
        return entity;
    }

    private int nextSortOrder(String userId) {
        List<TodoTaskEntity> existing = mapper.selectList(new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getDeleted, 0)
                .orderByDesc(TodoTaskEntity::getSortOrder));
        return existing.isEmpty() || existing.get(0).getSortOrder() == null
                ? 1 : existing.get(0).getSortOrder() + 1;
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

    private static TodoDtos.TodoVO toVO(TodoTaskEntity e) {
        return new TodoDtos.TodoVO(
                e.getId(), e.getTitle(), e.getSubject(), e.getStudyDate(), e.getDueDate(),
                e.getPriority(), e.getEstimatedMinutes(), e.getNote(), e.getStatus(),
                e.getStageId(), e.getSource(), e.getSortOrder());
    }
}
