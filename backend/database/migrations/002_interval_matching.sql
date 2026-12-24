-- Apply once to a database initialized by the earlier release, with the backend stopped.
-- NULL start preserves the exact timestamps of existing reports.
ALTER TABLE item_report
    ADD COLUMN occurred_at_start DATETIME DEFAULT NULL AFTER occurred_at,
    ADD KEY idx_report_match (type,status,category_id,occurred_at);

ALTER TABLE matching_rule
    ADD COLUMN time_decay_hours INT NOT NULL DEFAULT 6,
    ADD COLUMN priority_threshold INT NOT NULL DEFAULT 80,
    ADD COLUMN min_priority_coverage INT NOT NULL DEFAULT 75,
    ADD COLUMN min_text_score INT NOT NULL DEFAULT 60,
    ADD COLUMN min_score_gap INT NOT NULL DEFAULT 5;

UPDATE matching_rule SET priority_threshold=threshold_score WHERE threshold_score>priority_threshold;

ALTER TABLE match_result
    ADD COLUMN time_reliability DECIMAL(7,6) NOT NULL DEFAULT 1,
    ADD COLUMN time_gap_minutes INT NOT NULL DEFAULT 0,
    ADD COLUMN recommendation_level VARCHAR(12) NOT NULL DEFAULT 'CANDIDATE',
    ADD COLUMN decision_reason VARCHAR(24) NOT NULL DEFAULT 'SCORE_BELOW_PRIORITY',
    ADD COLUMN algorithm_version INT NOT NULL DEFAULT 1;

-- Rebuild results with the new rules on the next refresh; keep notification history.
UPDATE match_result SET active=0 WHERE active=1;
ALTER TABLE match_result ALTER COLUMN algorithm_version SET DEFAULT 2;
