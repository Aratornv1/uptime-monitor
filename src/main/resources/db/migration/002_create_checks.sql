CREATE TABLE checks (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    monitor_id       bigint      NOT NULL REFERENCES monitors (id) ON DELETE CASCADE,
    checked_at       timestamptz NOT NULL,
    success          boolean     NOT NULL,
    status_code      integer,
    response_time_ms integer,
    error            text
);

CREATE INDEX checks_monitor_time_idx ON checks (monitor_id, checked_at DESC);
