package com.yantuji.module.error.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.module.error.dto.ErrorDtos;
import com.yantuji.module.error.entity.ErrorBookEntity;
import com.yantuji.module.error.mapper.ErrorBookMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class ErrorBookService {

    private static final Set<String> DIFFICULTIES = Set.of("EASY", "MEDIUM", "HARD");

    private final ErrorBookMapper mapper;
    private final ErrorReviewTodoService reviewTodos;
    private final BusinessClock clock;

    public ErrorBookService(ErrorBookMapper mapper, ErrorReviewTodoService reviewTodos,
                            BusinessClock clock) {
        this.mapper = mapper;
        this.reviewTodos = reviewTodos;
        this.clock = clock;
    }

    @Transactional
    public ErrorDtos.ErrorVO create(String userId, ErrorDtos.CreateRequest request) {
        String difficulty = normalizeDifficulty(request.difficulty());
        LocalDate today = clock.today(userId);
        ErrorBookEntity entity = new ErrorBookEntity();
        entity.setUserId(userId);
        entity.setTitle(require(request.title(), "题干摘要"));
        entity.setSubject(require(request.subject(), "科目"));
        entity.setChapter(require(request.chapter(), "章节"));
        entity.setReason(request.reason() == null || request.reason().isBlank()
                ? "未分类" : request.reason().trim());
        entity.setDifficulty(difficulty);
        entity.setNextReviewDate(request.nextReviewDate() == null
                ? ErrorReviewTodoService.defaultReviewDate(today, difficulty)
                : request.nextReviewDate());
        LocalDateTime now = LocalDateTime.now();
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setDeleted(0);
        mapper.insert(entity);
        reviewTodos.reconcile(userId, entity);
        return toVO(entity, today);
    }

    @Transactional
    public ErrorDtos.ErrorVO update(String userId, Long id, ErrorDtos.UpdateRequest request) {
        ErrorBookEntity entity = owned(userId, id);
        if (request.title() != null) entity.setTitle(require(request.title(), "题干摘要"));
        if (request.subject() != null) entity.setSubject(require(request.subject(), "科目"));
        if (request.chapter() != null) entity.setChapter(require(request.chapter(), "章节"));
        if (request.reason() != null) {
            entity.setReason(request.reason().isBlank() ? "未分类" : request.reason().trim());
        }
        if (request.difficulty() != null) entity.setDifficulty(normalizeDifficulty(request.difficulty()));
        if (request.nextReviewDate() != null) {
            entity.setNextReviewDate(request.nextReviewDate());
        } else {
            entity.setNextReviewDate(ErrorReviewTodoService.defaultReviewDate(
                    clock.today(userId), entity.getDifficulty()));
        }
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        reviewTodos.reconcile(userId, entity);
        return toVO(entity, clock.today(userId));
    }

    @Transactional
    public void delete(String userId, Long id) {
        ErrorBookEntity entity = owned(userId, id);
        entity.setDeleted(1);
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        reviewTodos.removeGenerated(userId, id);
    }

    /** 列表查询会顺带把已到期的错题生成复盘任务，页面无需手动触发。 */
    public List<ErrorDtos.ErrorVO> list(String userId, String subject, String chapter,
                                        String difficulty, Boolean dueOnly) {
        reviewTodos.generateDue(userId);
        LocalDate today = clock.today(userId);
        LambdaQueryWrapper<ErrorBookEntity> q = new LambdaQueryWrapper<ErrorBookEntity>()
                .eq(ErrorBookEntity::getUserId, userId)
                .eq(ErrorBookEntity::getDeleted, 0)
                .eq(subject != null && !subject.isBlank(), ErrorBookEntity::getSubject, subject)
                .like(chapter != null && !chapter.isBlank(), ErrorBookEntity::getChapter, chapter)
                .eq(difficulty != null && !difficulty.isBlank(), ErrorBookEntity::getDifficulty,
                        difficulty == null ? null : difficulty.toUpperCase())
                .orderByAsc(ErrorBookEntity::getNextReviewDate)
                .orderByDesc(ErrorBookEntity::getId);
        if (Boolean.TRUE.equals(dueOnly)) {
            q.isNotNull(ErrorBookEntity::getNextReviewDate)
                    .le(ErrorBookEntity::getNextReviewDate, today);
        }
        return mapper.selectList(q).stream().map(e -> toVO(e, today)).toList();
    }

    public List<ErrorDtos.ErrorVO> due(String userId) {
        return list(userId, null, null, null, true);
    }

    public ErrorDtos.GenerateResult generateTodos(String userId) {
        int created = reviewTodos.generateDue(userId);
        long dueTotal = mapper.selectCount(new LambdaQueryWrapper<ErrorBookEntity>()
                .eq(ErrorBookEntity::getUserId, userId)
                .eq(ErrorBookEntity::getDeleted, 0)
                .isNotNull(ErrorBookEntity::getNextReviewDate)
                .le(ErrorBookEntity::getNextReviewDate, clock.today(userId)));
        return new ErrorDtos.GenerateResult(created, (int) dueTotal);
    }

    private ErrorBookEntity owned(String userId, Long id) {
        ErrorBookEntity entity = mapper.selectById(id);
        if (entity == null || !userId.equals(entity.getUserId()) || entity.getDeleted() == 1) {
            throw new BizException("错题不存在");
        }
        return entity;
    }

    private static String normalizeDifficulty(String difficulty) {
        if (difficulty == null || difficulty.isBlank()) {
            return "MEDIUM";
        }
        String normalized = difficulty.trim().toUpperCase();
        if (!DIFFICULTIES.contains(normalized)) {
            throw new BizException("不支持的难度: " + difficulty);
        }
        return normalized;
    }

    private static String require(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new BizException(label + "不能为空");
        }
        return value.trim();
    }

    private static ErrorDtos.ErrorVO toVO(ErrorBookEntity e, LocalDate today) {
        boolean due = e.getNextReviewDate() != null && !e.getNextReviewDate().isAfter(today);
        return new ErrorDtos.ErrorVO(e.getId(), e.getTitle(), e.getSubject(), e.getChapter(),
                e.getReason(), e.getDifficulty(), e.getNextReviewDate(), due, e.getCreatedAt());
    }
}
