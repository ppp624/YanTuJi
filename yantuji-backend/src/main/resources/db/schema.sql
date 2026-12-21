-- 研途记 P0 数据库结构（MySQL 8.0）
-- 全新库直接执行本脚本；已有演示库的旧表需按同一字段定义迁移后再灌入种子数据。

CREATE TABLE IF NOT EXISTS sys_user (
    id VARCHAR(64) PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(128) NOT NULL,
    nickname VARCHAR(64),
    role VARCHAR(16) NOT NULL DEFAULT 'USER',
    target_school VARCHAR(128),
    major VARCHAR(128),
    subjects VARCHAR(512) NOT NULL DEFAULT '政治,英语,数学,专业课',
    exam_date DATE NULL,
    daily_goal_minutes INT NOT NULL DEFAULT 240,
    cutover_hour INT NOT NULL DEFAULT 4,
    pomodoro_minutes INT NOT NULL DEFAULT 25,
    short_break_minutes INT NOT NULL DEFAULT 5,
    long_break_minutes INT NOT NULL DEFAULT 15,
    long_break_cycle INT NOT NULL DEFAULT 4,
    theme_mode VARCHAR(16) NOT NULL DEFAULT 'light',
    theme_color VARCHAR(16) NOT NULL DEFAULT '#4F46E5',
    onboarding_done TINYINT(1) NOT NULL DEFAULT 0,
    token_version INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    UNIQUE KEY uk_sys_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS subject (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    name VARCHAR(64) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    KEY idx_subject_user (user_id, deleted)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS plan_stage (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    name VARCHAR(64) NOT NULL,
    type VARCHAR(16) NOT NULL DEFAULT 'CUSTOM',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    planned_minutes INT NOT NULL,
    goal VARCHAR(512),
    status VARCHAR(16) NOT NULL DEFAULT 'NOT_STARTED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    KEY idx_stage_user_dates (user_id, start_date, end_date),
    KEY idx_stage_user_status (user_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS todo_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    title VARCHAR(128) NOT NULL DEFAULT '',
    subject VARCHAR(64) NOT NULL,
    study_date DATE NOT NULL,
    due_date DATE NULL,
    priority VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    estimated_minutes INT NOT NULL DEFAULT 0,
    note VARCHAR(512) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'TODO',
    stage_id BIGINT NULL,
    source VARCHAR(16) NOT NULL DEFAULT 'MANUAL',
    sort_order INT NOT NULL DEFAULT 0,
    rule_id VARCHAR(64) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    KEY idx_todo_user_date (user_id, study_date),
    KEY idx_todo_user_stage (user_id, stage_id),
    KEY idx_todo_user_rule_date (user_id, rule_id, study_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS pomodoro_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    subject VARCHAR(64) NOT NULL,
    task_id BIGINT NULL,
    stage_id BIGINT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NULL,
    planned_seconds BIGINT NOT NULL DEFAULT 1500,
    actual_seconds BIGINT NOT NULL DEFAULT 0,
    pause_seconds BIGINT NOT NULL DEFAULT 0,
    pause_started_at DATETIME NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DONE',
    anomaly TINYINT(1) NOT NULL DEFAULT 0,
    note VARCHAR(512) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    KEY idx_pomodoro_user_time (user_id, start_time),
    KEY idx_pomodoro_user_stage (user_id, stage_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS study_diary (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    study_date DATE NOT NULL,
    subject VARCHAR(64) NULL,
    content VARCHAR(200) NOT NULL,
    stage_id BIGINT NULL,
    archived TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    KEY idx_diary_user_date (user_id, study_date),
    KEY idx_diary_user_stage (user_id, stage_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS error_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL DEFAULT '',
    subject VARCHAR(64) NOT NULL,
    chapter VARCHAR(128) NOT NULL,
    reason VARCHAR(255) NOT NULL DEFAULT '',
    difficulty VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    next_review_date DATE NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    KEY idx_error_user_time (user_id, created_at),
    KEY idx_error_user_review (user_id, next_review_date, deleted)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS exam_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    subject VARCHAR(64) NOT NULL,
    paper_name VARCHAR(128) NOT NULL DEFAULT '',
    score INT NOT NULL,
    full_score INT NOT NULL,
    exam_time DATETIME NOT NULL,
    seq INT NOT NULL,
    KEY idx_exam_user_seq (user_id, subject, seq)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS daily_stats (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    study_date DATE NOT NULL,
    total_seconds BIGINT NOT NULL DEFAULT 0,
    task_total INT NOT NULL DEFAULT 0,
    task_done INT NOT NULL DEFAULT 0,
    error_new INT NOT NULL DEFAULT 0,
    exam_rate DOUBLE NULL,
    created_at DATETIME NOT NULL,
    UNIQUE KEY uk_daily_stats_user_date (user_id, study_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS diagnose_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_code VARCHAR(64) NOT NULL,
    metric VARCHAR(64) NOT NULL,
    operator VARCHAR(8) NOT NULL,
    threshold DOUBLE NOT NULL,
    window_days INT NOT NULL,
    scope VARCHAR(16) NOT NULL,
    severity VARCHAR(16) NOT NULL,
    message_template VARCHAR(512) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    priority INT NOT NULL DEFAULT 100,
    UNIQUE KEY uk_diagnose_rule_code (rule_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS diagnose_result (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    rule_code VARCHAR(64) NOT NULL,
    study_date DATE NOT NULL,
    scope_key VARCHAR(128) NOT NULL,
    severity VARCHAR(16) NOT NULL,
    message VARCHAR(512) NOT NULL,
    evidence_json TEXT NOT NULL,
    generated_at DATETIME NOT NULL,
    UNIQUE KEY uk_diagnose_result_idempotency (user_id, rule_code, scope_key, study_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- P1 迁移：已有演示库的 error_record 需要补齐错题本字段。
-- 用 PREPARE 做幂等 ALTER，避免 mysql 客户端对 DELIMITER 的依赖。
SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'error_record' AND COLUMN_NAME = 'title';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE error_record ADD COLUMN title VARCHAR(200) NOT NULL DEFAULT '''' AFTER user_id',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'error_record' AND COLUMN_NAME = 'reason';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE error_record ADD COLUMN reason VARCHAR(255) NOT NULL DEFAULT '''' AFTER chapter',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'error_record' AND COLUMN_NAME = 'difficulty';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE error_record ADD COLUMN difficulty VARCHAR(16) NOT NULL DEFAULT ''MEDIUM'' AFTER reason',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'error_record' AND COLUMN_NAME = 'next_review_date';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE error_record ADD COLUMN next_review_date DATE NULL AFTER difficulty',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'error_record' AND COLUMN_NAME = 'updated_at';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE error_record ADD COLUMN updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER created_at',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'error_record' AND COLUMN_NAME = 'deleted';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE error_record ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0 AFTER updated_at',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.STATISTICS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'error_record'
   AND INDEX_NAME = 'idx_error_user_review';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'CREATE INDEX idx_error_user_review ON error_record (user_id, next_review_date, deleted)',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

-- 试卷名称：已有库的 exam_record 幂等补列。
SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'exam_record' AND COLUMN_NAME = 'paper_name';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE exam_record ADD COLUMN paper_name VARCHAR(128) NOT NULL DEFAULT '''' AFTER subject',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

-- 主题与新手引导：已有库的 sys_user 幂等补列。
SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'theme_mode';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE sys_user ADD COLUMN theme_mode VARCHAR(16) NOT NULL DEFAULT ''light'' AFTER long_break_cycle',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'theme_color';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE sys_user ADD COLUMN theme_color VARCHAR(16) NOT NULL DEFAULT ''#4F46E5'' AFTER theme_mode',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;

SELECT COUNT(*) INTO @yantuji_has_col
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'onboarding_done';
SET @yantuji_ddl = IF(@yantuji_has_col = 0,
  'ALTER TABLE sys_user ADD COLUMN onboarding_done TINYINT(1) NOT NULL DEFAULT 0 AFTER theme_color',
  'SELECT 1');
PREPARE yantuji_stmt FROM @yantuji_ddl; EXECUTE yantuji_stmt; DEALLOCATE PREPARE yantuji_stmt;
