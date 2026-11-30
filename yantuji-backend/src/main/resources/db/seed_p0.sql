-- 研途记 P0 演示种子数据
-- 执行顺序：schema.sql -> data.sql -> seed_raw.sql -> seed_p0.sql
-- 演示账号：u-1001 / Passw0rd（BCrypt）
SET NAMES utf8mb4;

INSERT INTO sys_user
(id, username, password_hash, nickname, role, target_school, major, subjects, exam_date,
 daily_goal_minutes, cutover_hour, pomodoro_minutes, short_break_minutes, long_break_minutes,
 long_break_cycle, token_version, created_at, updated_at, deleted)
VALUES
('u-1001', 'demo', '$2a$10$bpXFDOPRQzmlihDPAvCKSekiukvJLUuTRtLRIu.pv8LY0AO0WRpoi', '研途记演示', 'USER',
 '目标大学', '计算机科学与技术', '政治,英语,数学,专业课', '2026-12-19',
 240, 4, 25, 5, 15, 4, 0, NOW(), NOW(), 0);

INSERT INTO subject (user_id, name, sort_order, deleted) VALUES
('u-1001', '政治', 0, 0),
('u-1001', '英语', 1, 0),
('u-1001', '数学', 2, 0),
('u-1001', '专业课', 3, 0);

INSERT INTO plan_stage
(id, user_id, name, type, start_date, end_date, planned_minutes, goal, status, created_at, updated_at, deleted)
VALUES
(1, 'u-1001', '强化阶段', 'INTENSIVE', '2026-11-01', '2026-12-10', 12000,
 '完成第二轮复习，数学错题闭环', 'IN_PROGRESS', NOW(), NOW(), 0);

UPDATE todo_task SET title = CONCAT(subject, ' · 历史任务 #', id), source = 'MANUAL',
                     priority = 'MEDIUM', stage_id = 1
 WHERE user_id = 'u-1001' AND (title IS NULL OR title = '');

INSERT INTO todo_task
(user_id, title, subject, study_date, due_date, priority, estimated_minutes, note, status,
 stage_id, source, sort_order)
VALUES
('u-1001', '数学 · 高数第3章错题复盘', '数学', '2026-11-25', '2026-11-25', 'HIGH', 90,
 '由章节错题堆积诊断生成', 'TODO', 1, 'DIAGNOSE', 100),
('u-1001', '英语 · 阅读真题精练', '英语', '2026-11-25', '2026-11-25', 'MEDIUM', 60,
 NULL, 'DOING', 1, 'MANUAL', 101),
('u-1001', '政治 · 马原第2章选择题', '政治', '2026-11-25', '2026-11-25', 'LOW', 45,
 NULL, 'DONE', 1, 'MANUAL', 102);

INSERT INTO study_diary
(user_id, study_date, subject, content, stage_id, archived, created_at, updated_at, deleted)
VALUES
('u-1001', '2026-11-18', '数学', '高数第3章错题集中，下午集中复盘了积分换元，正确率有提升。', 1, 0, NOW(), NOW(), 0),
('u-1001', '2026-11-25', '英语', '今天阅读两篇真题，长难句仍然吃力，明天继续拆分练习。', 1, 0, NOW(), NOW(), 0);

INSERT INTO pomodoro_record
(user_id, subject, task_id, stage_id, start_time, end_time, planned_seconds, actual_seconds,
 pause_seconds, status, anomaly, created_at, updated_at, deleted)
SELECT 'u-1001', '英语', id, 1, '2026-11-25 09:00:00', '2026-11-25 09:25:00', 1500, 1500,
       0, 'DONE', 0, NOW(), NOW(), 0
  FROM todo_task WHERE user_id = 'u-1001' AND title LIKE '英语%' LIMIT 1;

INSERT INTO pomodoro_record
(user_id, subject, task_id, stage_id, start_time, end_time, planned_seconds, actual_seconds,
 pause_seconds, status, anomaly, created_at, updated_at, deleted)
VALUES
('u-1001', '数学', NULL, 1, '2026-11-25 10:00:00', '2026-11-25 10:50:00', 1500, 3000, 0, 'DONE', 0, NOW(), NOW(), 0),
('u-1001', '政治', NULL, 1, '2026-11-25 11:00:00', '2026-11-25 11:20:00', 1500, 1200, 0, 'PARTIAL', 0, NOW(), NOW(), 0);
