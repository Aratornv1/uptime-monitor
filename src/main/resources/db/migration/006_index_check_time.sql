-- A block range index is very small. It helps the daily cleanup find old rows.
CREATE INDEX checks_checked_at_idx ON checks USING brin (checked_at);
