-- ============================================================
-- Clinical Rule Engine - PostgreSQL Schema
-- ============================================================

-- Criteria: reusable building blocks for rule conditions
CREATE TABLE criteria (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    field_name  VARCHAR(100) NOT NULL,
    operator    VARCHAR(30)  NOT NULL,  -- EQUALS, GREATER_THAN, BETWEEN, etc.
    data_type   VARCHAR(20)  NOT NULL,  -- NUMBER, STRING, BOOLEAN
    value       VARCHAR(100) NOT NULL,  -- primary comparison value
    value2      VARCHAR(100),           -- used for BETWEEN operator
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Rules: top-level rule metadata
CREATE TABLE rules (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(150) NOT NULL UNIQUE,
    description   VARCHAR(500),
    logic_type    VARCHAR(10)  NOT NULL DEFAULT 'AND', -- AND | OR
    is_active     BOOLEAN      NOT NULL DEFAULT FALSE,
    priority      INT          NOT NULL DEFAULT 0,
    event_type    VARCHAR(50),   -- VITALS, LAB_RESULT, MEDICATION, ENCOUNTER (null = any)
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Rule conditions: links rules to criteria (many-to-many)
CREATE TABLE rule_conditions (
    id           BIGSERIAL PRIMARY KEY,
    rule_id      BIGINT NOT NULL REFERENCES rules(id) ON DELETE CASCADE,
    criteria_id  BIGINT NOT NULL REFERENCES criteria(id),
    display_order INT NOT NULL DEFAULT 0
);

-- Rule actions: what to do when rule fires
CREATE TABLE rule_actions (
    id           BIGSERIAL PRIMARY KEY,
    rule_id      BIGINT       NOT NULL REFERENCES rules(id) ON DELETE CASCADE,
    action_type  VARCHAR(50)  NOT NULL,  -- ADD_ICD_CODE, ADD_CPT_CODE, CREATE_ALERT, CREATE_REFERRAL
    action_value VARCHAR(200) NOT NULL,  -- e.g. "3077F", "E11.9", "Cardiology"
    display_order INT NOT NULL DEFAULT 0
);

-- Patient events: persisted copy of every inbound event
-- payload stored as TEXT (JSON); cast to JSONB in queries if needed: payload::jsonb
CREATE TABLE patient_events (
    id          BIGSERIAL PRIMARY KEY,
    event_id    VARCHAR(100) NOT NULL UNIQUE, -- UUID sent by producer
    patient_id  VARCHAR(100) NOT NULL,
    event_type  VARCHAR(50)  NOT NULL,        -- VITALS, LAB_RESULT, etc.
    payload     TEXT         NOT NULL,
    received_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Triggered actions: concrete actions fired by the rule engine
CREATE TABLE triggered_actions (
    id           BIGSERIAL PRIMARY KEY,
    event_id     VARCHAR(100) NOT NULL,
    patient_id   VARCHAR(100) NOT NULL,
    rule_id      BIGINT       NOT NULL REFERENCES rules(id),
    rule_name    VARCHAR(150) NOT NULL,
    action_type  VARCHAR(50)  NOT NULL,
    action_value VARCHAR(200) NOT NULL,
    triggered_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Audit logs: full trace per event
CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    event_id        VARCHAR(100) NOT NULL,
    patient_id      VARCHAR(100) NOT NULL,
    event_type      VARCHAR(50)  NOT NULL,
    rules_evaluated INT          NOT NULL DEFAULT 0,
    rules_matched   INT          NOT NULL DEFAULT 0,
    matched_rules   TEXT,        -- comma-separated rule names
    actions_fired   INT          NOT NULL DEFAULT 0,
    status          VARCHAR(30)  NOT NULL DEFAULT 'PROCESSED',
    error_message   TEXT,
    processed_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ============================================================
-- Indexes
-- ============================================================
CREATE INDEX idx_patient_events_patient_id  ON patient_events(patient_id);
CREATE INDEX idx_patient_events_event_type  ON patient_events(event_type);
CREATE INDEX idx_triggered_actions_patient  ON triggered_actions(patient_id);
CREATE INDEX idx_triggered_actions_event    ON triggered_actions(event_id);
CREATE INDEX idx_audit_logs_patient_id      ON audit_logs(patient_id);
CREATE INDEX idx_audit_logs_event_id        ON audit_logs(event_id);
CREATE INDEX idx_rules_active               ON rules(is_active);
CREATE INDEX idx_rules_event_type           ON rules(event_type);

-- ============================================================
-- Sample Data: Hypertension CPT Rule (from spec)
-- ============================================================

-- Insert criteria
INSERT INTO criteria (name, description, field_name, operator, data_type, value, value2)
VALUES
    ('Age 18-75',        'Patient age between 18 and 75',      'age',        'BETWEEN',              'NUMBER', '18',  '75'),
    ('SystolicBP >= 140','Systolic blood pressure >= 140 mmHg','systolicBP', 'GREATER_THAN_EQUAL',   'NUMBER', '140', NULL),
    ('HbA1c > 9',        'HbA1c greater than 9 percent',       'hba1c',      'GREATER_THAN',         'NUMBER', '9',   NULL),
    ('BMI < 18',         'BMI less than 18 (underweight)',      'bmi',        'LESS_THAN',            'NUMBER', '18',  NULL),
    ('Metformin Active', 'Patient on Metformin',                'medicationName', 'EQUALS',           'STRING', 'Metformin', NULL);

-- Insert the Hypertension CPT rule
INSERT INTO rules (name, description, logic_type, is_active, priority, event_type)
VALUES ('Hypertension CPT Rule',
        'Triggers CPT code 3077F for patients aged 18-75 with elevated systolic BP',
        'AND', TRUE, 10, 'VITALS');

-- Link criteria to rule
INSERT INTO rule_conditions (rule_id, criteria_id, display_order)
SELECT r.id, c.id, 1 FROM rules r, criteria c
WHERE r.name = 'Hypertension CPT Rule' AND c.name = 'Age 18-75';

INSERT INTO rule_conditions (rule_id, criteria_id, display_order)
SELECT r.id, c.id, 2 FROM rules r, criteria c
WHERE r.name = 'Hypertension CPT Rule' AND c.name = 'SystolicBP >= 140';

-- Add action
INSERT INTO rule_actions (rule_id, action_type, action_value, display_order)
SELECT r.id, 'ADD_CPT_CODE', '3077F', 1 FROM rules r
WHERE r.name = 'Hypertension CPT Rule';

-- Insert a second example rule: High HbA1c Alert
INSERT INTO rules (name, description, logic_type, is_active, priority, event_type)
VALUES ('Diabetic High HbA1c Alert',
        'Creates alert for HbA1c > 9 in adult patients',
        'AND', TRUE, 5, 'LAB_RESULT');

INSERT INTO rule_conditions (rule_id, criteria_id, display_order)
SELECT r.id, c.id, 1 FROM rules r, criteria c
WHERE r.name = 'Diabetic High HbA1c Alert' AND c.name = 'Age 18-75';

INSERT INTO rule_conditions (rule_id, criteria_id, display_order)
SELECT r.id, c.id, 2 FROM rules r, criteria c
WHERE r.name = 'Diabetic High HbA1c Alert' AND c.name = 'HbA1c > 9';

INSERT INTO rule_actions (rule_id, action_type, action_value, display_order)
SELECT r.id, 'CREATE_ALERT', 'High HbA1c detected - review diabetes management', 1
FROM rules r WHERE r.name = 'Diabetic High HbA1c Alert';

INSERT INTO rule_actions (rule_id, action_type, action_value, display_order)
SELECT r.id, 'ADD_ICD_CODE', 'E11.65', 2
FROM rules r WHERE r.name = 'Diabetic High HbA1c Alert';
