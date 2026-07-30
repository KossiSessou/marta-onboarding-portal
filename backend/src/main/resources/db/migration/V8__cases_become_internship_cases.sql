-- V8: Make `cases` an internship case instead of a generic ticket.
--
-- specs.md §1 Stage 1: "HR creates the case here — school, department, start and end dates,
-- assigned POC (if any), acceptance date." None of those columns existed. What existed
-- instead was the field set of a scheduled-notification campaign (scheduled_cron,
-- target_roles, notify_*, reminder_offsets) plus a help-desk `priority`.
--
-- Deadline math in §7.2 anchors on the internship start date. CaseService was reading
-- cohort.start_date as a stand-in, so two interns in one cohort with different start dates
-- got identical, wrong deadlines.

-- 1. The fields §1 Stage 1 actually calls for.
ALTER TABLE cases ADD COLUMN school                 VARCHAR(255);
ALTER TABLE cases ADD COLUMN department             VARCHAR(120);
ALTER TABLE cases ADD COLUMN internship_start_date  DATE;
ALTER TABLE cases ADD COLUMN internship_end_date    DATE;
ALTER TABLE cases ADD COLUMN poc_user_id            UUID REFERENCES users(id);

-- 2. Backfill the start date from the cohort, which is where it was being read from.
UPDATE cases c
SET internship_start_date = co.start_date,
    internship_end_date   = co.end_date
FROM cohorts co
WHERE c.cohort_id = co.id
  AND c.internship_start_date IS NULL;

-- Templates carry no real dates; give them a placeholder so the NOT NULL below can hold.
UPDATE cases
SET internship_start_date = CURRENT_DATE
WHERE internship_start_date IS NULL;

ALTER TABLE cases ALTER COLUMN internship_start_date SET NOT NULL;

-- 3. Cohorts are deferred (§8), so a case must be creatable without one. Previously
--    cohort_id was NOT NULL, which forced HR to create a cohort before any case.
ALTER TABLE cases ALTER COLUMN cohort_id DROP NOT NULL;

-- 4. The status default was 'OPEN' — not a member of CaseStatus. V3 rewrote existing rows
--    but never touched the default, so any insert outside JPA produced a row that fails on
--    read. Constrain the column while we are here (no enum column had a CHECK).
ALTER TABLE cases ALTER COLUMN status SET DEFAULT 'OFFER_ACCEPTED';

UPDATE cases
SET status = 'OFFER_ACCEPTED'
WHERE status NOT IN ('OFFER_ACCEPTED', 'DOCUMENTS', 'TECH_PREP',
                     'ORIENTATION_SCHEDULED', 'ORIENTATION_COMPLETE', 'COMPLETE', 'WITHDRAWN');

ALTER TABLE cases ADD CONSTRAINT chk_cases_status CHECK (
    status IN ('OFFER_ACCEPTED', 'DOCUMENTS', 'TECH_PREP',
               'ORIENTATION_SCHEDULED', 'ORIENTATION_COMPLETE', 'COMPLETE', 'WITHDRAWN')
);

-- 5. BR-02: one non-terminal case per intern. specs.md §7 calls for a partial unique index;
--    there was none, and nothing checked it in code either.
CREATE UNIQUE INDEX uq_one_active_case_per_intern
    ON cases (intern_id)
    WHERE is_template = false
      AND status NOT IN ('COMPLETE', 'WITHDRAWN');

-- 6. Drop the campaign-scheduler columns. Nothing outside the Case entity ever read them —
--    no service, no DTO, no query.
ALTER TABLE cases DROP COLUMN scheduled_for;
ALTER TABLE cases DROP COLUMN scheduled_cron;
ALTER TABLE cases DROP COLUMN target_roles;
ALTER TABLE cases DROP COLUMN notify_intern;
ALTER TABLE cases DROP COLUMN notify_poc;
ALTER TABLE cases DROP COLUMN notify_service_desk;
ALTER TABLE cases DROP COLUMN notify_hr;
ALTER TABLE cases DROP COLUMN reminder_offsets;

-- 7. Drop `priority`. Ticket-think: §1–§6 never mention it, and readiness (BR-07) is about
--    named blockers, not a severity label. The Priority enum stays in Java because
--    InternPhaseProgress still maps it.
ALTER TABLE cases DROP COLUMN priority;

-- 8. Useful for the HR case table (§4: Intern / Department / Start Date / Phase / ...).
CREATE INDEX idx_cases_internship_start_date ON cases (internship_start_date);
CREATE INDEX idx_cases_poc_user_id ON cases (poc_user_id);
