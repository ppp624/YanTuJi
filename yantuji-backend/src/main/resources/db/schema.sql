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

CREATE TABLE IF NOT EXISTS pomodoro_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    subject VARCHAR(64) NOT NULL,
    start_time DATETIME NOT NULL,
    actual_seconds BIGINT NOT NULL,
    KEY idx_pomodoro_user_time (user_id, start_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS todo_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    subject VARCHAR(64) NOT NULL,
    study_date DATE NOT NULL,
    status VARCHAR(16) NOT NULL,
    KEY idx_todo_user_date (user_id, study_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS error_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    subject VARCHAR(64) NOT NULL,
    chapter VARCHAR(128) NOT NULL,
    created_at DATETIME NOT NULL,
    KEY idx_error_user_time (user_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS exam_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id VARCHAR(64) NOT NULL,
    subject VARCHAR(64) NOT NULL,
    score INT NOT NULL,
    full_score INT NOT NULL,
    exam_time DATETIME NOT NULL,
    seq INT NOT NULL,
    KEY idx_exam_user_seq (user_id, subject, seq)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
