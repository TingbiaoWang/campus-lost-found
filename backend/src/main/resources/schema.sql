CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    display_name VARCHAR(80) NOT NULL,
    email VARCHAR(150) DEFAULT NULL,
    role VARCHAR(16) NOT NULL DEFAULT 'USER',
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS registration_email_code (
    email VARCHAR(150) NOT NULL,
    code_hash VARCHAR(100) DEFAULT NULL,
    sent_at DATETIME(3) DEFAULT NULL,
    expires_at DATETIME(3) DEFAULT NULL,
    failed_attempts INT NOT NULL DEFAULT 0,
    PRIMARY KEY (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS report_dictionary (
    id BIGINT NOT NULL AUTO_INCREMENT,
    type VARCHAR(16) NOT NULL,
    name VARCHAR(80) NOT NULL,
    parent_id BIGINT DEFAULT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    KEY idx_report_dictionary_type (type),
    CONSTRAINT fk_dictionary_parent FOREIGN KEY (parent_id) REFERENCES report_dictionary(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO report_dictionary(id,type,name) VALUES
    (1,'CATEGORY','证件'),(2,'CATEGORY','电子产品'),(3,'CATEGORY','钥匙'),
    (4,'CATEGORY','书籍文具'),(5,'CATEGORY','衣物'),(6,'CATEGORY','钱包及随身物品'),
    (7,'CATEGORY','其他'),(101,'LOCATION','图书馆'),(102,'LOCATION','教学区'),
    (103,'LOCATION','宿舍区'),(104,'LOCATION','食堂'),(105,'LOCATION','运动场'),
    (106,'LOCATION','校园其他地点')
ON DUPLICATE KEY UPDATE id=id;

CREATE TABLE IF NOT EXISTS item_report (
    id BIGINT NOT NULL AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    type VARCHAR(12) NOT NULL,
    title VARCHAR(100) NOT NULL,
    category_id BIGINT NOT NULL,
    location_id BIGINT NOT NULL,
    occurred_at DATETIME NOT NULL,
    occurred_at_start DATETIME DEFAULT NULL,
    color VARCHAR(50) DEFAULT NULL,
    brand VARCHAR(100) DEFAULT NULL,
    description TEXT NOT NULL,
    private_feature TEXT DEFAULT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    review_reason VARCHAR(500) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_report_public (type,status,updated_at),
    KEY idx_report_match (type,status,category_id,occurred_at),
    KEY idx_report_owner (owner_id,updated_at),
    CONSTRAINT fk_report_owner FOREIGN KEY (owner_id) REFERENCES sys_user(id),
    CONSTRAINT fk_report_category FOREIGN KEY (category_id) REFERENCES report_dictionary(id),
    CONSTRAINT fk_report_location FOREIGN KEY (location_id) REFERENCES report_dictionary(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS item_report_photo (
    id BIGINT NOT NULL AUTO_INCREMENT,
    report_id BIGINT NOT NULL,
    content_type VARCHAR(32) NOT NULL,
    image_data MEDIUMBLOB NOT NULL,
    PRIMARY KEY (id),
    KEY idx_report_photo (report_id),
    CONSTRAINT fk_photo_report FOREIGN KEY (report_id) REFERENCES item_report(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS report_status_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    report_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    previous_status VARCHAR(20) DEFAULT NULL,
    next_status VARCHAR(20) NOT NULL,
    reason VARCHAR(500) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_report_log (report_id,created_at),
    CONSTRAINT fk_log_report FOREIGN KEY (report_id) REFERENCES item_report(id),
    CONSTRAINT fk_log_actor FOREIGN KEY (actor_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS matching_rule (
    category_id BIGINT NOT NULL,
    category_weight INT NOT NULL DEFAULT 20,
    location_weight INT NOT NULL DEFAULT 20,
    time_weight INT NOT NULL DEFAULT 15,
    color_weight INT NOT NULL DEFAULT 15,
    text_weight INT NOT NULL DEFAULT 30,
    threshold_score INT NOT NULL DEFAULT 65,
    time_decay_hours INT NOT NULL DEFAULT 6,
    priority_threshold INT NOT NULL DEFAULT 80,
    min_priority_coverage INT NOT NULL DEFAULT 75,
    min_text_score INT NOT NULL DEFAULT 60,
    min_score_gap INT NOT NULL DEFAULT 5,
    version INT NOT NULL DEFAULT 1,
    PRIMARY KEY (category_id),
    CONSTRAINT fk_matching_rule_category FOREIGN KEY (category_id) REFERENCES report_dictionary(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS match_result (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lost_report_id BIGINT NOT NULL,
    found_report_id BIGINT NOT NULL,
    score DECIMAL(5,2) NOT NULL,
    category_score DECIMAL(5,2) NOT NULL,
    location_score DECIMAL(5,2) NOT NULL,
    time_score DECIMAL(5,2) NOT NULL,
    color_score DECIMAL(5,2) DEFAULT NULL,
    text_score DECIMAL(5,2) NOT NULL,
    coverage DECIMAL(5,2) NOT NULL,
    time_reliability DECIMAL(7,6) NOT NULL DEFAULT 1,
    time_gap_minutes INT NOT NULL DEFAULT 0,
    recommendation_level VARCHAR(12) NOT NULL DEFAULT 'CANDIDATE',
    decision_reason VARCHAR(24) NOT NULL DEFAULT 'SCORE_BELOW_PRIORITY',
    algorithm_version INT NOT NULL DEFAULT 2,
    rule_version INT NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_match_pair (lost_report_id,found_report_id),
    KEY idx_match_found (found_report_id),
    CONSTRAINT fk_match_lost FOREIGN KEY (lost_report_id) REFERENCES item_report(id),
    CONSTRAINT fk_match_found FOREIGN KEY (found_report_id) REFERENCES item_report(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS claim_application (
    id BIGINT NOT NULL AUTO_INCREMENT,
    found_report_id BIGINT NOT NULL,
    lost_report_id BIGINT DEFAULT NULL,
    claimant_id BIGINT NOT NULL,
    proof TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    response_reason VARCHAR(500) DEFAULT NULL,
    handover_location VARCHAR(150) DEFAULT NULL,
    handover_at DATETIME DEFAULT NULL,
    claimant_confirmed TINYINT(1) NOT NULL DEFAULT 0,
    finder_confirmed TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_claim_found (found_report_id,status),
    KEY idx_claim_lost (lost_report_id,status),
    KEY idx_claim_claimant (claimant_id,status),
    CONSTRAINT fk_claim_found FOREIGN KEY (found_report_id) REFERENCES item_report(id),
    CONSTRAINT fk_claim_lost FOREIGN KEY (lost_report_id) REFERENCES item_report(id),
    CONSTRAINT fk_claim_user FOREIGN KEY (claimant_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS claim_message (
    id BIGINT NOT NULL AUTO_INCREMENT,
    claim_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    content VARCHAR(1000) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_claim_message (claim_id,id),
    CONSTRAINT fk_claim_message_claim FOREIGN KEY (claim_id) REFERENCES claim_application(id),
    CONSTRAINT fk_claim_message_user FOREIGN KEY (sender_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS claim_status_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    claim_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    action VARCHAR(32) NOT NULL,
    previous_status VARCHAR(20) DEFAULT NULL,
    next_status VARCHAR(20) NOT NULL,
    reason VARCHAR(500) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_claim_log (claim_id,id),
    CONSTRAINT fk_claim_log_claim FOREIGN KEY (claim_id) REFERENCES claim_application(id),
    CONSTRAINT fk_claim_log_actor FOREIGN KEY (actor_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notification (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type VARCHAR(24) NOT NULL,
    title VARCHAR(100) NOT NULL,
    content VARCHAR(500) NOT NULL,
    target_path VARCHAR(100) NOT NULL,
    read_at DATETIME DEFAULT NULL,
    event_key VARCHAR(150) DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_notification_event (user_id,event_key),
    KEY idx_notification_user (user_id,read_at,id),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
