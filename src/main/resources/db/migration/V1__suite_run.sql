CREATE TABLE suite_run (
    id           uuid PRIMARY KEY,
    state        text        NOT NULL,
    triggered_at timestamptz NOT NULL,
    started_at   timestamptz,
    finished_at  timestamptz,
    report       jsonb
);

CREATE INDEX suite_run_state_idx ON suite_run (state);
