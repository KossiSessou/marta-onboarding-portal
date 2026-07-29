-- V5: Add missing audit columns to tables created in V4
-- The Auditable base class adds created_by and updated_by columns.

ALTER TABLE onboarding_date_options ADD COLUMN created_by VARCHAR(320);
ALTER TABLE onboarding_date_options ADD COLUMN updated_by VARCHAR(320);

ALTER TABLE onboarding_date_selections ADD COLUMN created_by VARCHAR(320);
ALTER TABLE onboarding_date_selections ADD COLUMN updated_by VARCHAR(320);

ALTER TABLE onboarding_videos ADD COLUMN created_by VARCHAR(320);
ALTER TABLE onboarding_videos ADD COLUMN updated_by VARCHAR(320);

ALTER TABLE video_progress ADD COLUMN created_by VARCHAR(320);
ALTER TABLE video_progress ADD COLUMN updated_by VARCHAR(320);
