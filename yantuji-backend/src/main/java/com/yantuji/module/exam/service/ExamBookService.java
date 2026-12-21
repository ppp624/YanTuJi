package com.yantuji.module.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BusinessClock;
import com.yantuji.common.BizException;
import com.yantuji.module.exam.dto.ExamDtos;
import com.yantuji.module.exam.entity.ExamBookEntity;
import com.yantuji.module.exam.mapper.ExamBookMapper;
import com.yantuji.module.stats.service.DailyStatsAggregator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** 模考记录写入 exam_record， Immediate 重算当日日结供诊断规则读取。 */
@Service
public class ExamBookService {

    private final ExamBookMapper mapper;
    private final DailyStatsAggregator aggregator;
    private final BusinessClock clock;

    public ExamBookService(ExamBookMapper mapper, DailyStatsAggregator aggregator,
                           BusinessClock clock) {
        this.mapper = mapper;
        this.aggregator = aggregator;
        this.clock = clock;
    }

    @Transactional
    public ExamDtos.ExamVO create(String userId, ExamDtos.CreateRequest request) {
        validate(request.score(), request.fullScore());
        ExamBookEntity entity = new ExamBookEntity();
        entity.setUserId(userId);
        entity.setSubject(require(request.subject(), "科目"));
        entity.setPaperName(normalizePaperName(request.paperName()));
        entity.setScore(request.score());
        entity.setFullScore(request.fullScore());
        entity.setExamTime(examTime(request.examDate(), request.examTime()));
        entity.setSeq(nextSeq(userId, entity.getSubject()));
        mapper.insert(entity);
        aggregator.aggregate(userId, clock.of(entity.getExamTime(), userId));
        return toVO(entity, userId);
    }

    @Transactional
    public ExamDtos.ExamVO update(String userId, Long id, ExamDtos.UpdateRequest request) {
        ExamBookEntity entity = owned(userId, id);
        LocalDate oldDate = clock.of(entity.getExamTime(), userId);
        String oldSubject = entity.getSubject();
        if (request.subject() != null) entity.setSubject(require(request.subject(), "科目"));
        if (request.paperName() != null) entity.setPaperName(normalizePaperName(request.paperName()));
        if (request.score() != null || request.fullScore() != null) {
            int score = request.score() == null ? entity.getScore() : request.score();
            int fullScore = request.fullScore() == null ? entity.getFullScore() : request.fullScore();
            validate(score, fullScore);
            entity.setScore(score);
            entity.setFullScore(fullScore);
        }
        if (request.examDate() != null || request.examTime() != null) {
            LocalDate date = request.examDate() == null
                    ? clock.of(entity.getExamTime(), userId) : request.examDate();
            entity.setExamTime(examTime(date, request.examTime()));
        }
        if (!Objects.equals(oldSubject, entity.getSubject())) {
            entity.setSeq(nextSeq(userId, entity.getSubject()));
        }
        mapper.updateById(entity);
        aggregator.aggregate(userId, oldDate);
        aggregator.aggregate(userId, clock.of(entity.getExamTime(), userId));
        return toVO(entity, userId);
    }

    @Transactional
    public void delete(String userId, Long id) {
        ExamBookEntity entity = owned(userId, id);
        LocalDate date = clock.of(entity.getExamTime(), userId);
        mapper.deleteById(id);
        aggregator.aggregate(userId, date);
    }

    public List<ExamDtos.ExamVO> list(String userId, LocalDate from, LocalDate to, String subject) {
        int cutover = clock.cutoverHour(userId);
        LocalDateTime fromTime = from == null ? null : from.atStartOfDay().plusHours(cutover);
        LocalDateTime toTime = to == null ? null : to.plusDays(1).atStartOfDay().plusHours(cutover);
        return mapper.selectList(new LambdaQueryWrapper<ExamBookEntity>()
                        .eq(ExamBookEntity::getUserId, userId)
                        .eq(subject != null && !subject.isBlank(), ExamBookEntity::getSubject, subject)
                        .ge(fromTime != null, ExamBookEntity::getExamTime, fromTime)
                        .lt(toTime != null, ExamBookEntity::getExamTime, toTime)
                        .orderByDesc(ExamBookEntity::getExamTime))
                .stream().map(e -> toVO(e, userId)).toList();
    }

    public static double rate(int score, int fullScore) {
        validate(score, fullScore);
        return Math.round((double) score / fullScore * 10000d) / 10000d;
    }

    private static void validate(Integer score, Integer fullScore) {
        if (score == null || fullScore == null || fullScore <= 0) {
            throw new BizException("满分必须大于 0");
        }
        if (score < 0 || score > fullScore) {
            throw new BizException("分数必须在 0 与满分之间");
        }
    }

    private static LocalDateTime examTime(LocalDate date, LocalDateTime time) {
        if (date == null && time == null) {
            throw new BizException("考试日期不能为空");
        }
        if (time == null) {
            return date.atTime(9, 0);
        }
        return time;
    }

    private int nextSeq(String userId, String subject) {
        ExamBookEntity last = mapper.selectOne(new LambdaQueryWrapper<ExamBookEntity>()
                .eq(ExamBookEntity::getUserId, userId)
                .eq(ExamBookEntity::getSubject, subject)
                .orderByDesc(ExamBookEntity::getSeq)
                .last("limit 1"));
        return last == null || last.getSeq() == null ? 1 : last.getSeq() + 1;
    }

    private ExamBookEntity owned(String userId, Long id) {
        ExamBookEntity entity = mapper.selectById(id);
        if (entity == null || !userId.equals(entity.getUserId())) {
            throw new BizException("模考记录不存在");
        }
        return entity;
    }

    private static String require(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new BizException(label + "不能为空");
        }
        return value.trim();
    }

    private static String normalizePaperName(String value) {
        return value == null ? "" : value.trim();
    }

    private ExamDtos.ExamVO toVO(ExamBookEntity e, String userId) {
        return new ExamDtos.ExamVO(e.getId(), e.getSubject(), normalizePaperName(e.getPaperName()),
                e.getScore(), e.getFullScore(), rate(e.getScore(), e.getFullScore()),
                clock.of(e.getExamTime(), userId), e.getExamTime(), e.getSeq() == null ? 0 : e.getSeq());
    }
}
