-- HISTORICAL ONLY. Never run on Experiment V2 or an archived participant schema.
-- Additive MySQL upgrade for deployments using ddl-auto=validate.
-- Existing sessions and batch receipts keep NULL cohort_id.
CREATE TABLE study_cohort (
    id BINARY(16) NOT NULL PRIMARY KEY,
    mode ENUM('MAIN','PILOT','SYNTHETIC') NOT NULL,
    name VARCHAR(100) NOT NULL,
    tasks VARCHAR(64) NOT NULL
) ENGINE=InnoDB;

ALTER TABLE study_attempt
    ADD COLUMN cohort_id BINARY(16) NULL,
    ADD INDEX ix_study_attempt_cohort (cohort_id),
    ADD INDEX ix_study_attempt_participant (participant_id);

ALTER TABLE study_batch
    ADD COLUMN cohort_id BINARY(16) NULL,
    ADD INDEX ix_study_batch_cohort (cohort_id);
