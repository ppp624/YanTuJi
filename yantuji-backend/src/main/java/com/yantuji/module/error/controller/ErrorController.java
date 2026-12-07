package com.yantuji.module.error.controller;

import com.yantuji.common.R;
import com.yantuji.module.error.dto.ErrorDtos;
import com.yantuji.module.error.service.ErrorBookService;
import com.yantuji.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/errors")
public class ErrorController {

    private final ErrorBookService service;

    public ErrorController(ErrorBookService service) {
        this.service = service;
    }

    @PostMapping
    public R<ErrorDtos.ErrorVO> create(@Valid @RequestBody ErrorDtos.CreateRequest request) {
        return R.ok(service.create(UserContext.require(), request));
    }

    @PutMapping("/{id}")
    public R<ErrorDtos.ErrorVO> update(@PathVariable Long id,
                                       @RequestBody ErrorDtos.UpdateRequest request) {
        return R.ok(service.update(UserContext.require(), id, request));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(UserContext.require(), id);
        return R.ok();
    }

    @GetMapping
    public R<List<ErrorDtos.ErrorVO>> list(
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String chapter,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) Boolean dueOnly) {
        return R.ok(service.list(UserContext.require(), subject, chapter, difficulty, dueOnly));
    }

    @GetMapping("/due")
    public R<List<ErrorDtos.ErrorVO>> due() {
        return R.ok(service.due(UserContext.require()));
    }

    @PostMapping("/generate-todos")
    public R<ErrorDtos.GenerateResult> generateTodos() {
        return R.ok(service.generateTodos(UserContext.require()));
    }
}
