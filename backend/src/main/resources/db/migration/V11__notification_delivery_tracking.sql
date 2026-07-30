-- V11: Make notifications deliverable data rather than fire-and-forget side effects.
--
-- specs.md §7 (carrying §6.3–§6.4): "Row first, worker sends, dedupe key, exponential backoff,
-- file adapter in dev. Never send inline from a request handler."
--
-- None of the supporting columns existed. Two consequences:
--   * No dedupe key, and checkOverdueItems runs hourly (cron "0 0 * * * *"), so every open
--     overdue task generated a fresh row and a fresh email every hour, forever.
--   * No sent_at/status/attempt_count, so there was no retry, no backoff, and no way to build
--     §4's Admin "notification delivery log" — failures were swallowed with a log line.

ALTER TABLE notifications ADD COLUMN dedupe_key      VARCHAR(200);
ALTER TABLE notifications ADD COLUMN status          VARCHAR(16) NOT NULL DEFAULT 'PENDING';
ALTER TABLE notifications ADD COLUMN sent_at         TIMESTAMPTZ;
ALTER TABLE notifications ADD COLUMN attempt_count   INT NOT NULL DEFAULT 0;
ALTER TABLE notifications ADD COLUMN next_attempt_at TIMESTAMPTZ;
ALTER TABLE notifications ADD COLUMN last_error      TEXT;

-- Everything already in the table was sent inline at write time, successfully or not.
UPDATE notifications
SET status = 'SENT',
    sent_at = created_at,
    attempt_count = 1
WHERE sent_at IS NULL;

ALTER TABLE notifications ADD CONSTRAINT chk_notifications_status CHECK (
    status IN ('PENDING', 'SENT', 'FAILED', 'SUPPRESSED')
);

ALTER TABLE notifications ADD CONSTRAINT chk_notifications_category CHECK (
    category IN ('ACCOUNT_ACTIVATION', 'SERVICE_DESK_SETUP_REQUESTED',
                 'HR_BADGE_APPLICATION_REQUESTED', 'DOCUMENT_ACTION_REQUIRED',
                 'DOCUMENT_APPROVED', 'ONBOARDING_DATE_CONFIRMED', 'DEADLINE_REMINDER',
                 'ITEM_OVERDUE', 'ONBOARDING_COMPLETE')
);

-- This is what makes the scheduler idempotent (§6). Key shape is
-- {category}:{entityId}:{bucket} — e.g. ITEM_OVERDUE:<taskId>:2026-07-29, so an hourly sweep
-- inserts at most one row per task per day.
CREATE UNIQUE INDEX uq_notification_dedupe_key
    ON notifications (dedupe_key) WHERE dedupe_key IS NOT NULL;

-- Lets the sender claim work with SELECT ... FOR UPDATE SKIP LOCKED.
CREATE INDEX idx_notifications_pending
    ON notifications (status, next_attempt_at) WHERE status = 'PENDING';

-- Drop the unused second recipient model. `notifications.recipient_id` is the one that was
-- ever written or read; this join table and Notification.recipients were dead weight, and
-- two parallel recipient models invite the wrong one being used later.
DROP TABLE IF EXISTS user_notifications;
