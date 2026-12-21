-- HISTORICAL ONLY. Never run on Experiment V2 or an archived participant schema.
-- Additive upgrade from the cohort schema for a future coordinated release.
ALTER TABLE study_cohort ADD COLUMN materials_version VARCHAR(64) NULL;
ALTER TABLE study_attempt ADD COLUMN guide_progress TEXT NULL;
