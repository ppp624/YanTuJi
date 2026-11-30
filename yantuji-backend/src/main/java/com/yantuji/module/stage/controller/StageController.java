package com.yantuji.module.stage.controller;

import com.yantuji.common.R;
import com.yantuji.module.stage.dto.StageDtos;
import com.yantuji.module.stage.service.StageService;
import com.yantuji.module.todo.dto.TodoDtos;
import com.yantuji.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stages")
public class StageController {

    private final StageService stageService;

    public StageController(StageService stageService) {
        this.stageService = stageService;
    }

    @PostMapping
    public R<StageDtos.StageVO> create(@Valid @RequestBody StageDtos.CreateRequest request) {
        return R.ok(stageService.create(UserContext.require(), request));
    }

    @PutMapping("/{id}")
    public R<StageDtos.StageVO> update(@PathVariable Long id,
                                       @RequestBody StageDtos.UpdateRequest request) {
        return R.ok(stageService.update(UserContext.require(), id, request));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        stageService.delete(UserContext.require(), id);
        return R.ok();
    }

    @PatchMapping("/{id}/status")
    public R<StageDtos.StageVO> setStatus(@PathVariable Long id,
                                          @Valid @RequestBody StageDtos.StatusRequest request) {
        return R.ok(stageService.setStatus(UserContext.require(), id, request.status()));
    }

    @GetMapping
    public R<List<StageDtos.StageVO>> list() {
        return R.ok(stageService.list(UserContext.require()));
    }

    @GetMapping("/{id}")
    public R<StageDtos.StageVO> get(@PathVariable Long id) {
        return R.ok(stageService.get(UserContext.require(), id));
    }

    @GetMapping("/{id}/summary")
    public R<StageDtos.StageSummaryVO> summary(@PathVariable Long id) {
        return R.ok(stageService.summary(UserContext.require(), id));
    }

    @PostMapping("/{id}/todos/batch")
    public R<List<TodoDtos.TodoVO>> batchTodos(@PathVariable Long id,
                                               @Valid @RequestBody StageDtos.BatchTodoRequest request) {
        return R.ok(stageService.batchTodos(UserContext.require(), id, request));
    }
}
