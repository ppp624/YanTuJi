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
