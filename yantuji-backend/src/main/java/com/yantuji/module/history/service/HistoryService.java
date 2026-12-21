package com.yantuji.module.history.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantuji.common.BizException;
import com.yantuji.module.history.dto.HistoryDtos;
import com.yantuji.module.history.entity.HistoryEntity;
import com.yantuji.module.history.mapper.HistoryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** 诊断历史只读查询：复用 diagnose_result，按当前用户隔离并按业务日筛选。 */
@Service
@Transactional(readOnly = true)
public class HistoryService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final HistoryMapper mapper;

    public HistoryService(HistoryMapper mapper) {
        this.mapper = mapper;
    }

    public HistoryDtos.HistoryPage list(String userId, HistoryDtos.HistoryQuery query) {
        int page = page(query.page());
        int size = size(query.size());
        long total = mapper.selectCount(filters(userId, query));
        if (total == 0) {
            return new HistoryDtos.HistoryPage(List.of(), 0, page, size);
        }
        List<HistoryEntity> rows = mapper.selectList(filters(userId, query)
                .orderByDesc(HistoryEntity::getGeneratedAt)
                .orderByDesc(HistoryEntity::getId)
                .last("LIMIT " + ((page - 1) * size) + ", " + size));
        return new HistoryDtos.HistoryPage(rows.stream().map(HistoryService::toVO).toList(),
                total, page, size);
    }

    public HistoryDtos.HistoryVO detail(String userId, Long id) {
        HistoryEntity entity = mapper.selectById(id);
        if (entity == null || !userId.equals(entity.getUserId())) {
            throw new BizException("诊断历史不存在");
        }
        return toVO(entity);
    }

    private static LambdaQueryWrapper<HistoryEntity> filters(String userId, HistoryDtos.HistoryQuery query) {
        String severity = normalize(query.severity());
        String ruleCode = normalize(query.ruleCode());
        return new LambdaQueryWrapper<HistoryEntity>()
                .eq(HistoryEntity::getUserId, userId)
                .ge(query.from() != null, HistoryEntity::getStudyDate, query.from())
                .le(query.to() != null, HistoryEntity::getStudyDate, query.to())
                .eq(severity != null, HistoryEntity::getSeverity, severity)
                .eq(ruleCode != null, HistoryEntity::getRuleCode, ruleCode);
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static int page(int page) {
        return page < 1 ? DEFAULT_PAGE : page;
    }

    private static int size(int size) {
        return size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
    }

    private static HistoryDtos.HistoryVO toVO(HistoryEntity e) {
        return new HistoryDtos.HistoryVO(e.getId(), e.getRuleCode(), e.getStudyDate(), e.getScopeKey(),
                e.getSeverity(), e.getMessage(), e.getEvidenceJson(), e.getGeneratedAt());
    }
}
