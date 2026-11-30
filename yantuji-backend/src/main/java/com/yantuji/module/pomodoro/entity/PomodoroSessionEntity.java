package com.yantuji.module.pomodoro.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("pomodoro_record")
public class PomodoroSessionEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String userId;
    private String subject;
    private Long taskId;
    private Long stageId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Long plannedSeconds;
    private Long actualSeconds;
    private Long pauseSeconds;
    private LocalDateTime pauseStartedAt;
    private String status;
    private Integer anomaly;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public Long getStageId() { return stageId; }
    public void setStageId(Long stageId) { this.stageId = stageId; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public Long getPlannedSeconds() { return plannedSeconds; }
    public void setPlannedSeconds(Long plannedSeconds) { this.plannedSeconds = plannedSeconds; }
    public Long getActualSeconds() { return actualSeconds; }
    public void setActualSeconds(Long actualSeconds) { this.actualSeconds = actualSeconds; }
    public Long getPauseSeconds() { return pauseSeconds; }
    public void setPauseSeconds(Long pauseSeconds) { this.pauseSeconds = pauseSeconds; }
    public LocalDateTime getPauseStartedAt() { return pauseStartedAt; }
    public void setPauseStartedAt(LocalDateTime pauseStartedAt) { this.pauseStartedAt = pauseStartedAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getAnomaly() { return anomaly; }
    public void setAnomaly(Integer anomaly) { this.anomaly = anomaly; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
