CREATE TABLE teams (
    id                BIGSERIAL PRIMARY KEY,
    name              VARCHAR(200) NOT NULL UNIQUE,
    manager_person_id BIGINT NOT NULL REFERENCES people (id),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE people
    ADD COLUMN team_id BIGINT REFERENCES teams (id);

CREATE TABLE weeks (
    id             BIGSERIAL PRIMARY KEY,
    person_id      BIGINT NOT NULL REFERENCES people (id),
    week_start     DATE NOT NULL,
    state          VARCHAR(20) NOT NULL,
    comment        VARCHAR(1000),
    submitted_at   TIMESTAMPTZ,
    decided_at     TIMESTAMPTZ,
    decided_by_id  BIGINT REFERENCES people (id),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_week_person_start UNIQUE (person_id, week_start)
);

CREATE INDEX idx_weeks_person_start ON weeks (person_id, week_start);
