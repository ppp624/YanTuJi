package com.yantuji.module.todo.controller;

import com.yantuji.common.BizException;
import com.yantuji.common.BusinessClock;
import com.yantuji.common.R;
import com.yantuji.module.todo.dto.TodoDtos;
import com.yantuji.module.todo.service.TodoService;
import com.yantuji.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
@RequestMapping("/api/todos")
public class TodoController {

    private final TodoService todoService;
    private final BusinessClock clock;

    public TodoController(TodoService todoService, BusinessClock clock) {
        this.todoService = todoService;
        this.clock = clock;
    }

    @PostMapping
    public R<TodoDtos.TodoVO> create(@Valid @RequestBody TodoDtos.CreateRequest request) {
        return R.ok(todoService.create(UserContext.require(), request));
    }

    @PostMapping("/from-diagnose")
    public R<TodoDtos.TodoVO> fromDiagnose(
            @Valid @RequestBody TodoDtos.DiagnoseRequest request) {
        return R.ok(todoService.createFromDiagnose(UserContext.require(), request));
    }

    @PutMapping("/{id}")
    public R<TodoDtos.TodoVO> update(@PathVariable Long id,
                                     @RequestBody TodoDtos.UpdateRequest request) {
        return R.ok(todoService.update(UserContext.require(), id, request));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        todoService.delete(UserContext.require(), id);
        return R.ok();
    }

    @PatchMapping("/{id}/status")
    public R<TodoDtos.TodoVO> setStatus(@PathVariable Long id,
                                        @Valid @RequestBody TodoDtos.StatusRequest request) {
        return R.ok(todoService.setStatus(UserContext.require(), id, request.status()));
    }

    @PostMapping("/batch/status")
    public R<Integer> batchStatus(@RequestBody TodoDtos.BatchRequest request) {
        return R.ok(todoService.batchStatus(UserContext.require(), request.ids(), request.status()));
    }

    @PostMapping("/batch/delete")
    public R<Void> batchDelete(@RequestBody TodoDtos.BatchRequest request) {
        todoService.batchDelete(UserContext.require(), request.ids());
        return R.ok();
    }

    @PostMapping("/{id}/move")
    public R<Void> move(@PathVariable Long id, @RequestBody TodoDtos.MoveRequest request) {
        String direction = request == null || request.direction() == null ? "up" : request.direction();
        if (!"up".equalsIgnoreCase(direction) && !"down".equalsIgnoreCase(direction)) {
            throw new BizException("direction 仅支持 up 或 down");
        }
        todoService.move(UserContext.require(), id, direction);
        return R.ok();
    }

    @GetMapping
    public R<List<TodoDtos.TodoVO>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate studyDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Long stageId) {
        return R.ok(todoService.list(UserContext.require(), studyDate, from, to,
                subject, status, priority, source, stageId));
    }

    @GetMapping("/today")
    public R<List<TodoDtos.TodoVO>> today() {
        String userId = UserContext.require();
        return R.ok(todoService.list(userId, clock.today(userId), null, null,
                null, null, null, null, null));
    }

    @GetMapping("/stats")
    public R<TodoDtos.TodoStats> stats() {
        return R.ok(todoService.stats(UserContext.require()));
    }
}
