CREATE TABLE daily_stats (
    monitor_id bigint  NOT NULL REFERENCES monitors (id) ON DELETE CASCADE,
    day        date    NOT NULL,
    total      integer NOT NULL CHECK (total > 0),
    successful integer NOT NULL CHECK (successful BETWEEN 0 AND total),
    PRIMARY KEY (monitor_id, day)
);

INSERT INTO daily_stats (monitor_id, day, total, successful)
SELECT monitor_id, (checked_at AT TIME ZONE 'UTC')::date, count(*), count(*) FILTER (WHERE success)
FROM checks
GROUP BY 1, 2;
