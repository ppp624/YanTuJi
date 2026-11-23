INSERT IGNORE INTO diagnose_rule
(rule_code, metric, operator, threshold, window_days, scope, severity, message_template, enabled, priority)
VALUES
('HIGH_HOURS_LOW_DONE', 'subject_completion_rate', 'LT', 0.40, 7, 'SUBJECT', 'WARN',
 '{subject} 近 {window} 天投入 {hours} 小时，但任务完成率仅 {rate}，建议拆分任务、降低单日任务量', 1, 10),
('SUBJECT_SILENT', 'days_since_last_study', 'GTE', 7, 7, 'SUBJECT', 'INFO',
 '{subject} 已连续 {days} 天没有学习记录，建议安排一次短时复习保持手感', 1, 20),
('CHAPTER_ERROR_PILE', 'chapter_error_count', 'GTE', 6, 30, 'CHAPTER', 'WARN',
 '{subject} · {chapter} 近 30 天新增 {count} 道错题，该章节存在薄弱环节，建议安排专项复盘', 1, 30),
('EXAM_RATE_DROP', 'exam_rate_delta', 'LT', 0, 2, 'SUBJECT', 'ERROR',
 '{subject} 最近两次模考得分率连续下滑（{rate1} → {rate2}），建议回看这两次模考的错题分布', 1, 40);
