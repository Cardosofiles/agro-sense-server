CREATE TABLE devices (
    id BIGSERIAL PRIMARY KEY,
    mac_address VARCHAR(255) NOT NULL UNIQUE,
    owner_id UUID NOT NULL REFERENCES users(id),
    project_id BIGINT REFERENCES projects(id) ON DELETE SET NULL,
    nickname VARCHAR(255),
    manifest JSONB,
    config JSONB NOT NULL DEFAULT '{"update_interval_sec": 3600}'::jsonb,
    last_seen TIMESTAMP,
    config_updated_at TIMESTAMP,
    last_data_at TIMESTAMP
);
