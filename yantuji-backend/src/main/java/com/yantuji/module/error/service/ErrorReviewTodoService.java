package com.yantuji.module.error.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.module.error.entity.ErrorBookEntity;
import com.yantuji.module.error.mapper.ErrorBookMapper;
import com.yantuji.module.todo.entity.TodoTaskEntity;
import com.yantuji.module.todo.mapper.TodoTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** 错题到期复盘任务的生成与对账：幂等键 ERROR|错题ID|复习日。 */
@Service
public class ErrorReviewTodoService {

    private static final Set<String> DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");

    private final ErrorBookMapper mapper;
    private final TodoTaskMapper todoMapper;
    private final BusinessClock clock;

    public ErrorReviewTodoService(ErrorBookMapper mapper,
                                  TodoTaskMapper todoMapper,
                                  BusinessClock clock) {
        this.mapper = mapper;
        this.todoMapper = todoMapper;
        this.clock = clock;
    }

    /** 扫描所有到期错题，确保每条错题在每个复习日只有一条复盘任务。 */
    @Transactional
    public int generateDue(String userId) {
        LocalDate today = clock.today(userId);
        List<ErrorBookEntity> due = mapper.selectList(new LambdaQueryWrapper<ErrorBookEntity>()
                .eq(ErrorBookEntity::getUserId, userId)
                .eq(ErrorBookEntity::getDeleted, 0)
                .isNotNull(ErrorBookEntity::getNextReviewDate)
                .le(ErrorBookEntity::getNextReviewDate, today)
                .orderByAsc(ErrorBookEntity::getNextReviewDate)
                .orderByAsc(ErrorBookEntity::getId));
        int changed = 0;
        for (ErrorBookEntity error : due) {
            if (reconcile(userId, error)) {
                changed++;
            }
        }
        return changed;
    }

    /** 错题新增/编辑后对账：改复习日会改任务，删除复习日会撤掉未完成任务。 */
    @Transactional
    public boolean reconcile(String userId, ErrorBookEntity error) {
        String prefix = "ERROR|" + error.getId() + "|";
        List<TodoTaskEntity> active = todoMapper.selectList(new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getSource, "ERROR")
                .likeRight(TodoTaskEntity::getRuleId, prefix)
                .eq(TodoTaskEntity::getDeleted, 0)
                .ne(TodoTaskEntity::getStatus, "DONE")
                .orderByAsc(TodoTaskEntity::getId));

        if (error.getNextReviewDate() == null) {
            return softDelete(active);
        }

        String ruleId = ruleId(error.getId(), error.getNextReviewDate());
        String title = titleFor(error);
        String note = noteFor(error);
        TodoTaskEntity target = active.stream()
                .filter(t -> ruleId.equals(t.getRuleId()))
                .findFirst().orElse(null);

        boolean changed = false;
        if (target == null && !active.isEmpty()) {
            target = active.get(0);
            target.setRuleId(ruleId);
            changed = true;
        }
        if (target == null) {
            LocalDate today = clock.today(userId);
            if (error.getNextReviewDate().isAfter(today)) {
                return false;
            }
            target = new TodoTaskEntity();
            target.setUserId(userId);
            target.setStatus("TODO");
            target.setSortOrder(nextSortOrder(userId));
            target.setCreatedAt(LocalDateTime.now());
            changed = true;
        }
        if (applyPlan(target, error, ruleId, title, note)) {
            changed = true;
        }
        if (target.getId() == null) {
            todoMapper.insert(target);
        } else {
            todoMapper.updateById(target);
        }
        for (TodoTaskEntity stale : active) {
            if (!Objects.equals(stale.getId(), target.getId())) {
                changed |= softDelete(List.of(stale));
            }
        }
        return changed;
    }

    @Transactional
    public void removeGenerated(String userId, Long errorId) {
        String prefix = "ERROR|" + errorId + "|";
        List<TodoTaskEntity> active = todoMapper.selectList(new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getSource, "ERROR")
                .likeRight(TodoTaskEntity::getRuleId, prefix)
                .eq(TodoTaskEntity::getDeleted, 0));
        softDelete(active);
    }

    public static String ruleId(Long errorId, LocalDate reviewDate) {
        return "ERROR|" + errorId + "|" + reviewDate;
    }

    public static LocalDate defaultReviewDate(LocalDate today, String difficulty) {
        int days = switch (difficulty == null ? "MEDIUM" : difficulty.toUpperCase()) {
            case "HARD" -> 1;
            case "EASY" -> 7;
            default -> 3;
        };
        return today.plusDays(days);
    }

    private boolean applyPlan(TodoTaskEntity task, ErrorBookEntity error,
                              String ruleId, String title, String note) {
        boolean changed = false;
        if (!Objects.equals(task.getRuleId(), ruleId)) { task.setRuleId(ruleId); changed = true; }
        if (!Objects.equals(task.getTitle(), title)) { task.setTitle(title); changed = true; }
        if (!Objects.equals(task.getSubject(), error.getSubject())) { task.setSubject(error.getSubject()); changed = true; }
        if (!Objects.equals(task.getStudyDate(), error.getNextReviewDate())) { task.setStudyDate(error.getNextReviewDate()); changed = true; }
        if (!Objects.equals(task.getDueDate(), error.getNextReviewDate())) { task.setDueDate(error.getNextReviewDate()); changed = true; }
        String priority = priorityFor(error.getDifficulty());
        if (!Objects.equals(task.getPriority(), priority)) { task.setPriority(priority); changed = true; }
        Integer minutes = minutesFor(error.getDifficulty());
        if (!Objects.equals(task.getEstimatedMinutes(), minutes)) { task.setEstimatedMinutes(minutes); changed = true; }
        if (!Objects.equals(task.getNote(), note)) { task.setNote(note); changed = true; }
        if (!Objects.equals(task.getSource(), "ERROR")) { task.setSource("ERROR"); changed = true; }
        task.setUpdatedAt(LocalDateTime.now());
        return changed;
    }

    private boolean softDelete(List<TodoTaskEntity> tasks) {
        if (tasks.isEmpty()) {
            return false;
        }
        for (TodoTaskEntity task : tasks) {
            task.setDeleted(1);
            task.setUpdatedAt(LocalDateTime.now());
            todoMapper.updateById(task);
        }
        return true;
    }

    private int nextSortOrder(String userId) {
        List<TodoTaskEntity> existing = todoMapper.selectList(new LambdaQueryWrapper<TodoTaskEntity>()
                .eq(TodoTaskEntity::getUserId, userId)
                .eq(TodoTaskEntity::getDeleted, 0)
                .orderByDesc(TodoTaskEntity::getSortOrder));
        return existing.isEmpty() || existing.get(0).getSortOrder() == null
                ? 1 : existing.get(0).getSortOrder() + 1;
    }

    private static String titleFor(ErrorBookEntity error) {
        String raw = "复盘错题：" + n(error.getTitle()) + "（" + n(error.getSubject())
                + " · " + n(error.getChapter()) + "）";
        return raw.length() <= 128 ? raw : raw.substring(0, 128);
    }

    private static String noteFor(ErrorBookEntity error) {
        String difficulty = DIFFICULTIES.contains(n(error.getDifficulty()).toUpperCase())
                ? error.getDifficulty().toUpperCase() : "MEDIUM";
        return "错误原因：" + n(error.getReason()) + "；难度：" + difficulty;
    }

    private static String priorityFor(String difficulty) {
        return "HARD".equalsIgnoreCase(difficulty) ? "HIGH"
                : "EASY".equalsIgnoreCase(difficulty) ? "LOW" : "MEDIUM";
    }

    private static Integer minutesFor(String difficulty) {
        return "HARD".equalsIgnoreCase(difficulty) ? 45
                : "EASY".equalsIgnoreCase(difficulty) ? 15 : 30;
    }

    private static String n(String value) {
        return value == null ? "" : value;
    }
}
