-- V9: Give tasks an owner and a stable identity.
--
-- specs.md §5.5 defines each setup step with an owner (SERVICE_DESK or HR) and a code.
-- Neither column existed. Consequences:
--   * Service Desk could not be assigned work, so §4's "one flat queue" was impossible and
--     TASK_UPDATE denied them every write (they are neither HR nor case-assigned).
--   * CaseService stuffed the code into `description`, forcing the intern UI to filter on
--     description.startsWith("IT_") to hide it.
--   * V7 deduped on `title`, but its titles differ from the ones CaseService writes, so the
--     NOT EXISTS guard missed app-created rows and duplicated all four steps.

ALTER TABLE tasks ADD COLUMN code           VARCHAR(64);
ALTER TABLE tasks ADD COLUMN owner_role     VARCHAR(20);
ALTER TABLE tasks ADD COLUMN owner_user_id  UUID REFERENCES users(id);
ALTER TABLE tasks ADD COLUMN blocking       BOOLEAN NOT NULL DEFAULT true;
ALTER TABLE tasks ADD COLUMN waived         BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE tasks ADD COLUMN waived_reason  TEXT;
ALTER TABLE tasks ADD COLUMN notes          TEXT;

-- 1. Recover the code. App-created rows carry it verbatim in `description`, which is the
--    most reliable signal available; V7-created rows only have a title to go on.
UPDATE tasks
SET code = trim(description)
WHERE trim(coalesce(description, '')) IN (
    'IT_REQUEST_LAPTOP', 'IT_ACTIVATE_WORK_EMAIL',
    'IT_SUBMIT_BREEZE_CARD_REQUEST', 'HR_APPLY_FOR_BADGE'
);

-- 2. Fall back to titles, covering both conventions (V7's and CaseService's).
UPDATE tasks SET code = 'IT_REQUEST_LAPTOP'
WHERE code IS NULL AND lower(title) IN ('request laptop', 'submit it laptop request');

UPDATE tasks SET code = 'IT_ACTIVATE_WORK_EMAIL'
WHERE code IS NULL AND lower(title) IN ('activate work email account', 'activate work email');

UPDATE tasks SET code = 'IT_SUBMIT_BREEZE_CARD_REQUEST'
WHERE code IS NULL AND lower(title) = 'submit breeze card request';

UPDATE tasks SET code = 'HR_APPLY_FOR_BADGE'
WHERE code IS NULL AND lower(title) IN ('apply for building badge', 'apply for badge');

-- 3. Clear the description on rows where it was only ever a carrier for the code.
UPDATE tasks
SET description = NULL
WHERE code IS NOT NULL AND trim(coalesce(description, '')) = code;

-- 4. Drop duplicate setup steps created by V7 alongside app-created ones, keeping the
--    earliest row per (case, code) so completion history is preserved.
DELETE FROM tasks t
USING tasks keep
WHERE t.code IS NOT NULL
  AND t.code = keep.code
  AND t.case_id = keep.case_id
  AND (keep.created_at, keep.id) < (t.created_at, t.id);

-- 5. Owners, per the §5.5 table.
UPDATE tasks SET owner_role = 'SERVICE_DESK'
WHERE code IN ('IT_REQUEST_LAPTOP', 'IT_ACTIVATE_WORK_EMAIL', 'IT_SUBMIT_BREEZE_CARD_REQUEST');

UPDATE tasks SET owner_role = 'HR'
WHERE code = 'HR_APPLY_FOR_BADGE';

-- Anything left is an intern chore (document uploads, signatures) — that is all the seed
-- data and V7 ever produced besides the four setup steps.
UPDATE tasks SET owner_role = 'INTERN' WHERE owner_role IS NULL;

ALTER TABLE tasks ALTER COLUMN owner_role SET NOT NULL;

ALTER TABLE tasks ADD CONSTRAINT chk_tasks_owner_role CHECK (
    owner_role IN ('INTERN', 'HR', 'SERVICE_DESK', 'POC', 'ADMIN')
);

-- 6. BLOCKED is offered by the Service Desk queue's status dropdown but was absent from the
--    TaskStatus enum, so selecting it failed deserialization every time.
ALTER TABLE tasks ADD CONSTRAINT chk_tasks_status CHECK (
    status IN ('NOT_STARTED', 'IN_PROGRESS', 'BLOCKED', 'COMPLETED')
);

-- 7. Code is the identity for seeding, backfill and dedupe from here on. Titles are display
--    strings and must never be used as join keys again.
CREATE UNIQUE INDEX uq_task_code_per_case ON tasks (case_id, code) WHERE code IS NOT NULL;

CREATE INDEX idx_tasks_owner_role ON tasks (owner_role);
CREATE INDEX idx_tasks_owner_user_id ON tasks (owner_user_id);
