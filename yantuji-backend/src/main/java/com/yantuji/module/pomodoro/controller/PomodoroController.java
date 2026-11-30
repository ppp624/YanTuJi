package com.yantuji.module.pomodoro.controller;

import com.yantuji.common.R;
import com.yantuji.module.pomodoro.dto.PomodoroDtos;
import com.yantuji.module.pomodoro.service.PomodoroService;
import com.yantuji.security.UserContext;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/api/pomodoro")
public class PomodoroController {

    private final PomodoroService pomodoroService;

    public PomodoroController(PomodoroService pomodoroService) {
        this.pomodoroService = pomodoroService;
    }

    @GetMapping("/config")
    public R<PomodoroDtos.ConfigVO> config() {
        return R.ok(pomodoroService.config(UserContext.require()));
    }

    @PutMapping("/config")
    public R<PomodoroDtos.ConfigVO> updateConfig(@RequestBody PomodoroDtos.ConfigRequest request) {
        return R.ok(pomodoroService.updateConfig(UserContext.require(), request));
    }

    @PostMapping("/start")
    public R<PomodoroDtos.SessionVO> start(@Valid @RequestBody PomodoroDtos.StartRequest request) {
        return R.ok(pomodoroService.start(UserContext.require(), request));
    }

    @PostMapping("/{id}/pause")
    public R<PomodoroDtos.SessionVO> pause(@PathVariable Long id) {
        return R.ok(pomodoroService.pause(UserContext.require(), id));
    }

    @PostMapping("/{id}/resume")
    public R<PomodoroDtos.SessionVO> resume(@PathVariable Long id) {
        return R.ok(pomodoroService.resume(UserContext.require(), id));
    }

    @PostMapping("/{id}/finish")
    public R<PomodoroDtos.SessionVO> finish(@PathVariable Long id) {
        return R.ok(pomodoroService.finish(UserContext.require(), id));
    }

    @PostMapping("/{id}/abandon")
    public R<PomodoroDtos.SessionVO> abandon(@PathVariable Long id) {
        return R.ok(pomodoroService.abandon(UserContext.require(), id));
    }

    @GetMapping("/running")
    public R<PomodoroDtos.SessionVO> running() {
        return R.ok(pomodoroService.running(UserContext.require()));
    }

    @GetMapping("/sessions")
    public R<List<PomodoroDtos.SessionVO>> sessions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return R.ok(pomodoroService.sessions(UserContext.require(), from, to));
    }

    @GetMapping("/board")
    public R<PomodoroDtos.BoardVO> board() {
        return R.ok(pomodoroService.board(UserContext.require()));
    }
}
