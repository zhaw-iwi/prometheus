-- HISTORICAL ONLY. Never run on Experiment V2 or an archived participant schema.
-- Apply after schema-guide.sql when releasing the workflow comparison.
ALTER TABLE study_attempt ADD COLUMN workflow_condition VARCHAR(16) NULL;
ALTER TABLE study_turn ADD COLUMN entry_route VARCHAR(16) NULL, ADD COLUMN navigation_id BINARY(16) NULL;
