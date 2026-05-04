CREATE TABLE measurements (
    id BIGSERIAL PRIMARY KEY,
    device_id BIGINT NOT NULL REFERENCES devices(id) ON DELETE CASCADE,
    timestamp TIMESTAMP NOT NULL,
    data JSONB NOT NULL
);
CREATE INDEX idx_measurements_device_timestamp ON measurements(device_id, timestamp);
