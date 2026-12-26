CREATE TABLE alerts (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    incident_id     bigint      NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    kind            text        NOT NULL CHECK (kind IN ('DOWN', 'RECOVERED')),
    attempts        integer     NOT NULL DEFAULT 0,
    next_attempt_at timestamptz NOT NULL DEFAULT now(),
    sent_at         timestamptz,
    last_error      text,
    UNIQUE (incident_id, kind)
);

CREATE INDEX alerts_unsent_idx ON alerts (next_attempt_at) WHERE sent_at IS NULL;
