ALTER TABLE users
    ADD COLUMN status_reason     VARCHAR(1000),
    ADD COLUMN status_changed_at TIMESTAMP,
    ADD COLUMN status_changed_by BIGINT;