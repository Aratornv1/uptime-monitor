# Database

The service uses PostgreSQL 18. All times are stored as `timestamptz` and handled in Java as `Instant`.

```mermaid
erDiagram
    monitors ||--o{ checks : has
    monitors ||--o{ incidents : has
    monitors ||--o{ daily_stats : has
    incidents ||--|{ alerts : triggers
```

## Tables

### `monitors`

One row for each site. It stores both the settings and the current state.

```sql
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
```

### `checks`

One row for each check. This table grows the fastest.

```sql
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
```

`status_code` and `response_time_ms` are empty when no response arrived. `error` is a short code such as `TIMEOUT`, `DNS_ERROR`, `CONNECTION_REFUSED`, `TLS_ERROR`, or `HTTP_STATUS`.

### `incidents`

One row for each period of downtime. An empty `resolved_at` means that the incident is still open.

```sql
CREATE TABLE incidents (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    monitor_id  bigint      NOT NULL REFERENCES monitors (id) ON DELETE CASCADE,
    started_at  timestamptz NOT NULL,
    resolved_at timestamptz CHECK (resolved_at >= started_at),
    cause       text        NOT NULL
);

CREATE UNIQUE INDEX incidents_one_open_idx ON incidents (monitor_id) WHERE resolved_at IS NULL;
CREATE INDEX incidents_monitor_time_idx ON incidents (monitor_id, started_at DESC);
```

The partial unique index guarantees that a monitor has at most one open incident, even if the Java code has a bug.

### `alerts`

The outbox: messages waiting to be sent, and messages already sent.

```sql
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
```

After a failed attempt, the delay doubles: 10 seconds, 20 seconds, 40 seconds, and so on, up to one hour.

### `daily_stats`

The number of checks for each monitor and day in UTC. It is updated in the same transaction that saves a check.

```sql
CREATE TABLE daily_stats (
    monitor_id bigint  NOT NULL REFERENCES monitors (id) ON DELETE CASCADE,
    day        date    NOT NULL,
    total      integer NOT NULL CHECK (total > 0),
    successful integer NOT NULL CHECK (successful BETWEEN 0 AND total),
    PRIMARY KEY (monitor_id, day)
);
```

This table repeats information from `checks` on purpose. Counting 30 days of checks for 20 monitors reads 864,000 rows on every visit to the status page. With `daily_stats`, the page reads 600.

### `schema_migrations`

The migration runner creates this table to remember which files it has applied.

```sql
CREATE TABLE IF NOT EXISTS schema_migrations (
    version    integer     PRIMARY KEY,
    name       text        NOT NULL,
    applied_at timestamptz NOT NULL DEFAULT now()
);
```

## Key queries

### Claim monitors that are due

```sql
WITH due AS MATERIALIZED (
    SELECT id
    FROM monitors
    WHERE NOT paused AND next_check_at <= now()
    ORDER BY next_check_at
    LIMIT ?
    FOR UPDATE SKIP LOCKED
)
UPDATE monitors
SET next_check_at = now() + make_interval(secs => interval_seconds)
FROM due
WHERE monitors.id = due.id
RETURNING monitors.*;
```

`SKIP LOCKED` ignores rows that another worker is already claiming. `MATERIALIZED` makes PostgreSQL run the inner query only once, so the limit is always respected. If the service crashes after claiming a monitor, one check is lost and the next one runs at the normal time.

### Calculate uptime for each day

```sql
SELECT monitor_id, day, total, successful
FROM daily_stats
WHERE day >= ?
ORDER BY monitor_id, day;
```

Days without checks are not returned. The page must show them as "no data", not as 0% or 100%.

### Latest failed checks

The admin page reads failed checks of all monitors. The partial index `checks_failed_idx` holds only failures, so it stays small.

## Migrations

- Files are stored in `src/main/resources/db/migration` with names such as `001_create_monitors.sql`.
- `Migrations.java` lists the files, because Java cannot list the contents of a jar in a simple way. A test checks that no file is missing from the list.
- They run in order when the service starts, each in its own transaction.
- A migration that has been merged is never edited. A new file fixes the mistake.
- The runner takes a PostgreSQL advisory lock, so two copies of the service cannot migrate at the same time.

## Data retention

A monitor with a 60-second interval creates 1,440 rows a day. Twenty monitors create 864,000 rows in 30 days. A daily job deletes checks older than 35 days, in batches of 5,000 rows to keep each transaction short. A small block range index on `checked_at` helps it find them. Incidents and daily numbers are kept.
