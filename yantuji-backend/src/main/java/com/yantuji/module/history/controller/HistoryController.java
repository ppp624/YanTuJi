package com.yantuji.module.history.controller;

import com.yantuji.common.R;
import com.yantuji.module.history.dto.HistoryDtos;
import com.yantuji.module.history.service.HistoryService;
import com.yantuji.security.UserContext;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryService service;

    public HistoryController(HistoryService service) {
        this.service = service;
    }

    @GetMapping
    public R<HistoryDtos.HistoryPage> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String ruleCode,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return R.ok(service.list(UserContext.require(),
                new HistoryDtos.HistoryQuery(from, to, severity, ruleCode, page, size)));
    }

    @GetMapping("/{id}")
    public R<HistoryDtos.HistoryVO> detail(@PathVariable Long id) {
        return R.ok(service.detail(UserContext.require(), id));
    }
}
