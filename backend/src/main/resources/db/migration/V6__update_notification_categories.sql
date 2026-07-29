-- V6: Update notification categories to §6 business event types
-- Map old categories to new ones
UPDATE notifications SET category = 'ITEM_OVERDUE' WHERE category = 'TASK_OVERDUE';
UPDATE notifications SET category = 'DEADLINE_REMINDER' WHERE category = 'TASK_DUE';
UPDATE notifications SET category = 'DOCUMENT_ACTION_REQUIRED' WHERE category IN ('DOCUMENT_REQUESTED', 'DOCUMENT_UPLOADED');
UPDATE notifications SET category = 'DOCUMENT_APPROVED' WHERE category IN ('DOCUMENT_APPROVED', 'DOCUMENT_REJECTED');
UPDATE notifications SET category = 'ONBOARDING_DATE_CONFIRMED' WHERE category = 'ORIENTATION_REMINDER';
UPDATE notifications SET category = 'ONBOARDING_COMPLETE' WHERE category = 'CASE_STATUS_CHANGE';

-- Drop categories no longer in §6
-- PostgreSQL will error if any rows still reference these, but the UPDATEs above should catch them
