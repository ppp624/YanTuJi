package com.yantuji.module.exam.controller;

import com.yantuji.common.R;
import com.yantuji.module.exam.dto.ExamDtos;
import com.yantuji.module.exam.service.ExamBookService;
import com.yantuji.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamBookService service;

    public ExamController(ExamBookService service) {
        this.service = service;
    }

    @PostMapping
    public R<ExamDtos.ExamVO> create(@Valid @RequestBody ExamDtos.CreateRequest request) {
        return R.ok(service.create(UserContext.require(), request));
    }

    @PutMapping("/{id}")
    public R<ExamDtos.ExamVO> update(@PathVariable Long id,
                                     @RequestBody ExamDtos.UpdateRequest request) {
        return R.ok(service.update(UserContext.require(), id, request));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(UserContext.require(), id);
        return R.ok();
    }

    @GetMapping
    public R<List<ExamDtos.ExamVO>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String subject) {
        return R.ok(service.list(UserContext.require(), from, to, subject));
    }
}
