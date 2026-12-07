CREATE TABLE process_measurements (
    id UUID PRIMARY KEY,
    process_id UUID NOT NULL,
    metric_key VARCHAR(40) NOT NULL,
    metric_value NUMERIC(5, 2) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    recorded_by UUID NOT NULL,
    recorded_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_process_measurements_process
        FOREIGN KEY (process_id) REFERENCES business_processes (id) ON DELETE CASCADE,
    CONSTRAINT fk_process_measurements_user
        FOREIGN KEY (recorded_by) REFERENCES app_users (id),
    CONSTRAINT ck_process_measurements_metric
        CHECK (metric_key IN ('COMPLETION_PERCENT')),
    CONSTRAINT ck_process_measurements_value
        CHECK (metric_value >= 0 AND metric_value <= 100),
    CONSTRAINT ck_process_measurements_unit
        CHECK (unit = 'percent')
);

CREATE INDEX ix_process_measurements_process_recorded
    ON process_measurements (process_id, recorded_at);
