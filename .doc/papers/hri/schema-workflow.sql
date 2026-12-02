-- Apply after schema-guide.sql when releasing the workflow comparison.
ALTER TABLE study_attempt ADD COLUMN workflow_condition VARCHAR(16) NULL;
