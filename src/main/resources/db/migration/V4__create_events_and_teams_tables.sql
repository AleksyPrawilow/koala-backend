CREATE TABLE events (
    id                    UUID PRIMARY KEY,
    name                  VARCHAR(255) NOT NULL,
    description           TEXT,
    participant_category  VARCHAR(20)  NOT NULL,
    max_teams             INTEGER      NOT NULL,
    participant_notes     TEXT,
    status                VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    start_date            DATE         NOT NULL,
    end_date              DATE         NOT NULL,
    registration_deadline TIMESTAMPTZ  NOT NULL,
    created_by            UUID,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_events_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_events_participant_category CHECK (participant_category IN ('PRIMARY', 'SECONDARY')),
    CONSTRAINT chk_events_max_teams CHECK (max_teams > 0),
    CONSTRAINT chk_events_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'FINISHED', 'ARCHIVED')),
    CONSTRAINT chk_events_dates CHECK (end_date >= start_date)
);

CREATE UNIQUE INDEX idx_events_name ON events(lower(name));
CREATE INDEX idx_events_status ON events(status);

CREATE TABLE teams (
    id                 UUID PRIMARY KEY,
    event_id           UUID         NOT NULL,
    school_id          UUID         NOT NULL, -- placeholder: FK to schools(id) is added with the schools table
    name               VARCHAR(255) NOT NULL,
    status             VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    guardian_id        UUID,
    guardian_confirmed BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by         UUID,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_teams_event      FOREIGN KEY (event_id)    REFERENCES events(id),
    CONSTRAINT fk_teams_guardian   FOREIGN KEY (guardian_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_teams_created_by FOREIGN KEY (created_by)  REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_teams_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT uq_teams_id_event UNIQUE (id, event_id) -- target of the composite FK in team_members
);

CREATE UNIQUE INDEX idx_teams_event_name ON teams(event_id, lower(name));
CREATE INDEX idx_teams_school ON teams(school_id);
CREATE INDEX idx_teams_guardian ON teams(guardian_id);

CREATE TABLE team_members (
    team_id    UUID    NOT NULL,
    event_id   UUID    NOT NULL,
    user_id    UUID    NOT NULL,
    is_captain BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_team_members PRIMARY KEY (team_id, user_id),
    CONSTRAINT fk_team_members_team FOREIGN KEY (team_id, event_id)
        REFERENCES teams(id, event_id) ON DELETE CASCADE,
    CONSTRAINT fk_team_members_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT uq_team_members_event_user UNIQUE (event_id, user_id)
);

CREATE UNIQUE INDEX idx_team_members_one_captain ON team_members(team_id) WHERE is_captain;
CREATE INDEX idx_team_members_user ON team_members(user_id);
