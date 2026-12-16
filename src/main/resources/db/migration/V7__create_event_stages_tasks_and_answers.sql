CREATE TABLE event_stages (
    id         UUID PRIMARY KEY,
    event_id   UUID         NOT NULL,
    name       VARCHAR(255) NOT NULL,
    sort_order INTEGER      NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_event_stages_event FOREIGN KEY (event_id) REFERENCES events(id),
    CONSTRAINT uq_event_stages_event_order UNIQUE (event_id, sort_order)
        DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE tasks (
    id              UUID PRIMARY KEY,
    stage_id        UUID         NOT NULL,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    sort_order      INTEGER      NOT NULL,
    auto_check      BOOLEAN      NOT NULL DEFAULT FALSE,
    expected_answer TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_tasks_stage FOREIGN KEY (stage_id) REFERENCES event_stages(id),
    CONSTRAINT uq_tasks_stage_order UNIQUE (stage_id, sort_order)
        DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT chk_tasks_expected_answer CHECK (NOT auto_check OR expected_answer IS NOT NULL)
);

CREATE TABLE answers (
    id              UUID PRIMARY KEY,
    team_id         UUID        NOT NULL,
    task_id         UUID        NOT NULL,
    answer          TEXT        NOT NULL DEFAULT '',
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_answers_team FOREIGN KEY (team_id) REFERENCES teams(id),
    CONSTRAINT fk_answers_task FOREIGN KEY (task_id) REFERENCES tasks(id),
    CONSTRAINT uq_answers_team_task UNIQUE (team_id, task_id),
    CONSTRAINT chk_answers_status CHECK (status IN ('DRAFT', 'SENT'))
);

CREATE INDEX idx_answers_task ON answers(task_id);
