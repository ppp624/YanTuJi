package com.yantuji.dailystats;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.dailystats.persistence.ErrorRecordEntity;
import com.yantuji.dailystats.persistence.ErrorRecordMapper;
import com.yantuji.dailystats.persistence.ExamRecordEntity;
import com.yantuji.dailystats.persistence.ExamRecordMapper;
import com.yantuji.dailystats.persistence.PomodoroEntity;
import com.yantuji.dailystats.persistence.PomodoroMapper;
import com.yantuji.dailystats.persistence.TodoEntity;
import com.yantuji.dailystats.persistence.TodoMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RawDataRepository {

    private final PomodoroMapper pomodoroMapper;
    private final TodoMapper todoMapper;
    private final ErrorRecordMapper errorRecordMapper;
    private final ExamRecordMapper examRecordMapper;

    public RawDataRepository(PomodoroMapper pomodoroMapper, TodoMapper todoMapper,
                             ErrorRecordMapper errorRecordMapper, ExamRecordMapper examRecordMapper) {
        this.pomodoroMapper = pomodoroMapper;
        this.todoMapper = todoMapper;
        this.errorRecordMapper = errorRecordMapper;
        this.examRecordMapper = examRecordMapper;
    }

    public List<Pomodoro> pomodoros(String userId) {
        return pomodoroMapper.selectList(query(PomodoroEntity::getUserId, userId)).stream()
                .map(e -> new Pomodoro(e.getUserId(), e.getSubject(), e.getStartTime(), e.getActualSeconds()))
                .toList();
    }

    public List<Todo> todos(String userId) {
        return todoMapper.selectList(query(TodoEntity::getUserId, userId)).stream()
                .map(e -> new Todo(e.getUserId(), e.getSubject(), e.getStudyDate(), done(e.getStatus())))
                .toList();
    }

    public List<ErrorEntry> errors(String userId) {
        return errorRecordMapper.selectList(query(ErrorRecordEntity::getUserId, userId)).stream()
                .map(e -> new ErrorEntry(e.getUserId(), e.getSubject(), e.getChapter(), e.getCreatedAt()))
                .toList();
    }

    public List<Exam> exams(String userId) {
        return examRecordMapper.selectList(query(ExamRecordEntity::getUserId, userId)).stream()
                .map(e -> new Exam(e.getUserId(), e.getSubject(), e.getScore(), e.getFullScore(),
                        e.getExamTime(), e.getSeq()))
                .toList();
    }

    private static <T> LambdaQueryWrapper<T> query(
            com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, ?> getter, String userId) {
        return new LambdaQueryWrapper<T>().eq(getter, userId);
    }

    private static boolean done(String status) {
        return "DONE".equalsIgnoreCase(status) || "完成".equals(status);
    }
}
