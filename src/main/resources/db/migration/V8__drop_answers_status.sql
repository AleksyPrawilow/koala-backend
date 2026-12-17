-- Answers can be changed until the event ends, so they no longer need a DRAFT/SENT status.
ALTER TABLE answers
    DROP CONSTRAINT chk_answers_status,
    DROP COLUMN status;
