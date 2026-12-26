CREATE TABLE incidents (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    monitor_id  bigint      NOT NULL REFERENCES monitors (id) ON DELETE CASCADE,
    started_at  timestamptz NOT NULL,
    resolved_at timestamptz CHECK (resolved_at >= started_at),
    cause       text        NOT NULL
);

CREATE UNIQUE INDEX incidents_one_open_idx ON incidents (monitor_id) WHERE resolved_at IS NULL;
CREATE INDEX incidents_monitor_time_idx ON incidents (monitor_id, started_at DESC);
