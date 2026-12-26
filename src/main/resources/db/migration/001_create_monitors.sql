CREATE TABLE monitors (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name                 text        NOT NULL CHECK (length(name) BETWEEN 1 AND 100),
    url                  text        NOT NULL CHECK (length(url) <= 2048),
    interval_seconds     integer     NOT NULL DEFAULT 60 CHECK (interval_seconds BETWEEN 30 AND 86400),
    timeout_seconds      integer     NOT NULL DEFAULT 10 CHECK (timeout_seconds BETWEEN 1 AND 20),
    failure_threshold    integer     NOT NULL DEFAULT 2  CHECK (failure_threshold BETWEEN 1 AND 10),
    paused               boolean     NOT NULL DEFAULT false,
    status               text        NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'UP', 'DOWN')),
    consecutive_failures integer     NOT NULL DEFAULT 0 CHECK (consecutive_failures >= 0),
    next_check_at        timestamptz NOT NULL DEFAULT now(),
    created_at           timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX monitors_due_idx ON monitors (next_check_at) WHERE NOT paused;
