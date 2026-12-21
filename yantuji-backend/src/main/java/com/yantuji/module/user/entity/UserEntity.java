package com.yantuji.module.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("sys_user")
public class UserEntity {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    private String username;
    private String passwordHash;
    private String nickname;
    private String role;
    private String targetSchool;
    private String major;
    private String subjects;
    private LocalDate examDate;
    private Integer dailyGoalMinutes;
    private Integer cutoverHour;
    private Integer pomodoroMinutes;
    private Integer shortBreakMinutes;
    private Integer longBreakMinutes;
    private Integer longBreakCycle;
    private String themeMode;
    private String themeColor;
    private Integer onboardingDone;
    private Integer tokenVersion;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getTargetSchool() { return targetSchool; }
    public void setTargetSchool(String targetSchool) { this.targetSchool = targetSchool; }
    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }
    public String getSubjects() { return subjects; }
    public void setSubjects(String subjects) { this.subjects = subjects; }
    public LocalDate getExamDate() { return examDate; }
    public void setExamDate(LocalDate examDate) { this.examDate = examDate; }
    public Integer getDailyGoalMinutes() { return dailyGoalMinutes; }
    public void setDailyGoalMinutes(Integer dailyGoalMinutes) { this.dailyGoalMinutes = dailyGoalMinutes; }
    public Integer getCutoverHour() { return cutoverHour; }
    public void setCutoverHour(Integer cutoverHour) { this.cutoverHour = cutoverHour; }
    public Integer getPomodoroMinutes() { return pomodoroMinutes; }
    public void setPomodoroMinutes(Integer pomodoroMinutes) { this.pomodoroMinutes = pomodoroMinutes; }
    public Integer getShortBreakMinutes() { return shortBreakMinutes; }
    public void setShortBreakMinutes(Integer shortBreakMinutes) { this.shortBreakMinutes = shortBreakMinutes; }
    public Integer getLongBreakMinutes() { return longBreakMinutes; }
    public void setLongBreakMinutes(Integer longBreakMinutes) { this.longBreakMinutes = longBreakMinutes; }
    public Integer getLongBreakCycle() { return longBreakCycle; }
    public void setLongBreakCycle(Integer longBreakCycle) { this.longBreakCycle = longBreakCycle; }
    public String getThemeMode() { return themeMode; }
    public void setThemeMode(String themeMode) { this.themeMode = themeMode; }
    public String getThemeColor() { return themeColor; }
    public void setThemeColor(String themeColor) { this.themeColor = themeColor; }
    public Integer getOnboardingDone() { return onboardingDone; }
    public void setOnboardingDone(Integer onboardingDone) { this.onboardingDone = onboardingDone; }
    public Integer getTokenVersion() { return tokenVersion; }
    public void setTokenVersion(Integer tokenVersion) { this.tokenVersion = tokenVersion; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
