package com.yantuji.module.diary.controller;

import com.yantuji.common.R;
import com.yantuji.module.diary.dto.DiaryDtos;
import com.yantuji.module.diary.service.DiaryService;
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
@RequestMapping("/api/diary")
public class DiaryController {

    private final DiaryService diaryService;

    public DiaryController(DiaryService diaryService) {
        this.diaryService = diaryService;
    }

    @PostMapping
    public R<DiaryDtos.DiaryVO> create(@Valid @RequestBody DiaryDtos.CreateRequest request) {
        return R.ok(diaryService.create(UserContext.require(), request));
    }

    @PutMapping("/{id}")
    public R<DiaryDtos.DiaryVO> update(@PathVariable Long id,
                                       @RequestBody DiaryDtos.UpdateRequest request) {
        return R.ok(diaryService.update(UserContext.require(), id, request));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        diaryService.delete(UserContext.require(), id);
        return R.ok();
    }

    @PostMapping("/{id}/archive")
    public R<DiaryDtos.DiaryVO> archive(@PathVariable Long id,
                                        @RequestParam(defaultValue = "true") boolean archived) {
        return R.ok(diaryService.archive(UserContext.require(), id, archived));
    }

    @GetMapping
    public R<List<DiaryDtos.DiaryVO>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean archived) {
        return R.ok(diaryService.list(UserContext.require(), from, to, subject, keyword, archived));
    }

    @GetMapping("/draft")
    public R<DiaryDtos.DraftVO> draft(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(diaryService.draft(UserContext.require(), date));
    }
}
