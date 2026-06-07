-- H2-compatible schema for unit/integration tests
-- Differences from PostgreSQL schema:
--   * JSONB → JSON (H2 does not support JSONB)
--   * BIGSERIAL → BIGINT AUTO_INCREMENT
--   * No index statements (H2 supports them but we keep it simple)

CREATE TABLE IF NOT EXISTS criteria (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL UNIQUE,
    description VARCHAR(255),
    field_name  VARCHAR(100)  NOT NULL,
    operator    VARCHAR(30)   NOT NULL,
    data_type   VARCHAR(20)   NOT NULL,
    value       VARCHAR(100)  NOT NULL,
    value2      VARCHAR(100),
    created_at  TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS rules (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(150)  NOT NULL UNIQUE,
    description VARCHAR(500),
    logic_type  VARCHAR(10)   NOT NULL DEFAULT 'AND',
    is_active   BOOLEAN       NOT NULL DEFAULT FALSE,
    priority    INT           NOT NULL DEFAULT 0,
    event_type  VARCHAR(50),
    created_at  TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS rule_conditions (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_id       BIGINT NOT NULL REFERENCES rules(id) ON DELETE CASCADE,
    criteria_id   BIGINT NOT NULL REFERENCES criteria(id),
    display_order INT    NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS rule_actions (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_id       BIGINT       NOT NULL REFERENCES rules(id) ON DELETE CASCADE,
    action_type   VARCHAR(50)  NOT NULL,
    action_value  VARCHAR(200) NOT NULL,
    display_order INT          NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS patient_events (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id    VARCHAR(100)  NOT NULL UNIQUE,
    patient_id  VARCHAR(100)  NOT NULL,
    event_type  VARCHAR(50)   NOT NULL,
    payload     VARCHAR(4000) NOT NULL,
    received_at TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS triggered_actions (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id     VARCHAR(100) NOT NULL,
    patient_id   VARCHAR(100) NOT NULL,
    rule_id      BIGINT       NOT NULL REFERENCES rules(id),
    rule_name    VARCHAR(150) NOT NULL,
    action_type  VARCHAR(50)  NOT NULL,
    action_value VARCHAR(200) NOT NULL,
    triggered_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id        VARCHAR(100) NOT NULL,
    patient_id      VARCHAR(100) NOT NULL,
    event_type      VARCHAR(50)  NOT NULL,
    rules_evaluated INT          NOT NULL DEFAULT 0,
    rules_matched   INT          NOT NULL DEFAULT 0,
    matched_rules   VARCHAR(500),
    actions_fired   INT          NOT NULL DEFAULT 0,
    status          VARCHAR(30)  NOT NULL DEFAULT 'PROCESSED',
    error_message   VARCHAR(2000),
    processed_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Sample data for integration tests
INSERT INTO criteria (name, description, field_name, operator, data_type, value, value2)
VALUES
    ('Age 18-75',        'Patient age between 18 and 75',      'age',        'BETWEEN',            'NUMBER', '18',  '75'),
    ('SystolicBP >= 140','Systolic BP >= 140 mmHg',            'systolicBP', 'GREATER_THAN_EQUAL', 'NUMBER', '140', NULL),
    ('HbA1c > 9',        'HbA1c greater than 9 percent',       'hba1c',      'GREATER_THAN',       'NUMBER', '9',   NULL);

INSERT INTO rules (name, description, logic_type, is_active, priority, event_type)
VALUES
    ('Hypertension CPT Rule', 'Triggers CPT 3077F for BP >= 140, age 18-75', 'AND', TRUE, 10, 'VITALS'),
    ('Diabetic High HbA1c Alert', 'Alert for HbA1c > 9 in adults', 'AND', TRUE, 5, 'LAB_RESULT');

-- Hypertension rule conditions
INSERT INTO rule_conditions (rule_id, criteria_id, display_order)
SELECT r.id, c.id, 1 FROM rules r, criteria c
WHERE r.name = 'Hypertension CPT Rule' AND c.name = 'Age 18-75';

INSERT INTO rule_conditions (rule_id, criteria_id, display_order)
SELECT r.id, c.id, 2 FROM rules r, criteria c
WHERE r.name = 'Hypertension CPT Rule' AND c.name = 'SystolicBP >= 140';

-- Hypertension action
INSERT INTO rule_actions (rule_id, action_type, action_value, display_order)
SELECT r.id, 'ADD_CPT_CODE', '3077F', 1 FROM rules r WHERE r.name = 'Hypertension CPT Rule';

-- HbA1c rule conditions
INSERT INTO rule_conditions (rule_id, criteria_id, display_order)
SELECT r.id, c.id, 1 FROM rules r, criteria c
WHERE r.name = 'Diabetic High HbA1c Alert' AND c.name = 'Age 18-75';

INSERT INTO rule_conditions (rule_id, criteria_id, display_order)
SELECT r.id, c.id, 2 FROM rules r, criteria c
WHERE r.name = 'Diabetic High HbA1c Alert' AND c.name = 'HbA1c > 9';

-- HbA1c actions
INSERT INTO rule_actions (rule_id, action_type, action_value, display_order)
SELECT r.id, 'CREATE_ALERT', 'High HbA1c detected - review diabetes management', 1
FROM rules r WHERE r.name = 'Diabetic High HbA1c Alert';

INSERT INTO rule_actions (rule_id, action_type, action_value, display_order)
SELECT r.id, 'ADD_ICD_CODE', 'E11.65', 2
FROM rules r WHERE r.name = 'Diabetic High HbA1c Alert';
