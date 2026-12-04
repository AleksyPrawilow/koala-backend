DROP TABLE team_members;

ALTER TABLE teams
    DROP CONSTRAINT uq_teams_id_event,
    ADD COLUMN captain_id UUID  NOT NULL,
    ADD COLUMN members    JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD CONSTRAINT fk_teams_captain FOREIGN KEY (captain_id) REFERENCES users(id),
    ADD CONSTRAINT uq_teams_event_captain UNIQUE (event_id, captain_id),
    ADD CONSTRAINT chk_teams_members_is_array CHECK (jsonb_typeof(members) = 'array');

CREATE INDEX idx_teams_captain ON teams(captain_id);
