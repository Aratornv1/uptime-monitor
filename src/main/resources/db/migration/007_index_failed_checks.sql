CREATE INDEX checks_failed_idx ON checks (checked_at DESC) WHERE NOT success;
