package com.yantuji.module.diary.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.module.diary.dto.DiaryDtos;
import com.yantuji.module.diary.entity.StudyDiaryEntity;
import com.yantuji.module.diary.mapper.StudyDiaryMapper;
import com.yantuji.module.pomodoro.dto.PomodoroDtos;
import com.yantuji.module.pomodoro.service.PomodoroService;
import com.yantuji.module.todo.dto.TodoDtos;
import com.yantuji.module.todo.service.TodoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class DiaryService {

    private final StudyDiaryMapper mapper;
    private final BusinessClock clock;
    private final PomodoroService pomodoroService;
    private final TodoService todoService;

    public DiaryService(StudyDiaryMapper mapper, BusinessClock clock,
                        PomodoroService pomodoroService, TodoService todoService) {
        this.mapper = mapper;
        this.clock = clock;
        this.pomodoroService = pomodoroService;
        this.todoService = todoService;
    }

    @Transactional
    public DiaryDtos.DiaryVO create(String userId, DiaryDtos.CreateRequest request) {
        String content = request.content() == null ? "" : request.content().trim();
        if (content.isEmpty()) {
            throw new BizException("心得内容不能为空");
        }
        if (content.length() > 200) {
            throw new BizException("心得不超过 200 字");
        }
        LocalDateTime now = LocalDateTime.now();
        StudyDiaryEntity entity = new StudyDiaryEntity();
        entity.setUserId(userId);
        entity.setStudyDate(request.studyDate() == null ? clock.today(userId) : request.studyDate());
        entity.setSubject(request.subject() == null || request.subject().isBlank()
                ? null : request.subject().trim());
        entity.setContent(content);
        entity.setArchived(0);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setDeleted(0);
        mapper.insert(entity);
        return toVO(entity);
    }

    @Transactional
    public DiaryDtos.DiaryVO update(String userId, Long id, DiaryDtos.UpdateRequest request) {
        StudyDiaryEntity entity = owned(userId, id);
        if (request.studyDate() != null) {
            entity.setStudyDate(request.studyDate());
        }
        if (request.subject() != null) {
            entity.setSubject(request.subject().isBlank() ? null : request.subject().trim());
        }
        if (request.content() != null) {
            String content = request.content().trim();
            if (content.isEmpty() || content.length() > 200) {
                throw new BizException("心得内容需为 1-200 字");
            }
            entity.setContent(content);
        }
        if (request.archived() != null) {
            entity.setArchived(request.archived() == 1 ? 1 : 0);
        }
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        return toVO(entity);
    }

    @Transactional
    public void delete(String userId, Long id) {
        StudyDiaryEntity entity = owned(userId, id);
        entity.setDeleted(1);
        mapper.updateById(entity);
    }

    @Transactional
    public DiaryDtos.DiaryVO archive(String userId, Long id, boolean archived) {
        StudyDiaryEntity entity = owned(userId, id);
        entity.setArchived(archived ? 1 : 0);
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.updateById(entity);
        return toVO(entity);
    }

    public List<DiaryDtos.DiaryVO> list(String userId, LocalDate from, LocalDate to,
                                        String subject, String keyword, Boolean archived) {
        String keywordValue = keyword == null || keyword.isBlank() ? null : keyword.trim();
        Integer archivedValue = archived == null ? null : (archived ? 1 : 0);
        LambdaQueryWrapper<StudyDiaryEntity> q = new LambdaQueryWrapper<StudyDiaryEntity>()
                .eq(StudyDiaryEntity::getUserId, userId)
                .eq(StudyDiaryEntity::getDeleted, 0)
                .ge(from != null, StudyDiaryEntity::getStudyDate, from)
                .le(to != null, StudyDiaryEntity::getStudyDate, to)
                .eq(subject != null && !subject.isBlank(), StudyDiaryEntity::getSubject, subject)
                .like(keywordValue != null, StudyDiaryEntity::getContent, keywordValue)
                .eq(archivedValue != null, StudyDiaryEntity::getArchived, archivedValue)
                .orderByDesc(StudyDiaryEntity::getStudyDate)
                .orderByDesc(StudyDiaryEntity::getId);
        return mapper.selectList(q).stream().map(DiaryService::toVO).toList();
    }

    public DiaryDtos.DraftVO draft(String userId, LocalDate date) {
        LocalDate target = date == null ? clock.today(userId) : date;
        long seconds = 0L;
        for (PomodoroDtos.SessionVO session : pomodoroService.sessions(userId, target, target)) {
            if (!"DONE".equals(session.status()) && !"PARTIAL".equals(session.status())) {
                continue;
            }
            if (session.startTime() != null && target.equals(clock.of(session.startTime(), userId))) {
                seconds += session.actualSeconds() == null ? 0L : session.actualSeconds();
            }
        }
        List<String> doneTodos = new ArrayList<>();
        for (TodoDtos.TodoVO todo : todoService.list(userId, target, null, null,
                null, "DONE", null, null, null)) {
            if (doneTodos.size() < 5) {
                doneTodos.add(todo.title());
            }
        }
        StringBuilder text = new StringBuilder();
        text.append("【").append(target).append(" 学习小结】\n");
        text.append("今日专注 ").append(seconds / 60).append(" 分钟，完成 ")
                .append(doneTodos.size()).append(" 项任务。");
        if (!doneTodos.isEmpty()) {
            text.append("\n已完成：").append(String.join("、", doneTodos));
        }
        return new DiaryDtos.DraftVO(target, text.toString(), seconds, doneTodos);
    }

    private StudyDiaryEntity owned(String userId, Long id) {
        StudyDiaryEntity entity = mapper.selectById(id);
        if (entity == null || !userId.equals(entity.getUserId()) || entity.getDeleted() == 1) {
            throw new BizException("日记不存在");
        }
        return entity;
    }

    private static DiaryDtos.DiaryVO toVO(StudyDiaryEntity e) {
        return new DiaryDtos.DiaryVO(
                e.getId(), e.getStudyDate(), e.getSubject(), e.getContent(), e.getStageId(),
                e.getArchived() != null && e.getArchived() == 1, e.getCreatedAt());
    }
}
