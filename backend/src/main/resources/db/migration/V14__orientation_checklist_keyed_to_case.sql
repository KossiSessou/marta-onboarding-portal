-- V14: Key the day-of checklist to the case.
--
-- orientation_checklists was keyed on (intern_id, cohort_id) while the §5.2 date selection is
-- keyed on case_id, so nothing joined a checklist to the date the intern actually chose. That
-- made BR-08 ("a case cannot complete before the day-of steps are recorded") and BR-09 ("photo,
-- badge, laptop, and credentials all recorded") unenforceable — and indeed CaseService.update let
-- anyone set status = COMPLETE with no checks at all.
--
-- Two further consequences this fixes: cohort_id was NOT NULL here even though V8 made cohorts
-- optional on cases, and no code path or migration ever inserted a row, so HR's day-of console was
-- permanently empty.

ALTER TABLE orientation_checklists ADD COLUMN case_id UUID REFERENCES cases(id) ON DELETE CASCADE;

-- Backfill by intern, preferring a cohort match where both sides have one. No-op on a fresh
-- database, since nothing ever created a checklist row.
UPDATE orientation_checklists oc
SET case_id = c.id
FROM cases c
WHERE oc.case_id IS NULL
  AND c.intern_id = oc.intern_id
  AND c.is_template = false
  AND (c.cohort_id IS NULL OR c.cohort_id = oc.cohort_id);

-- Anything that could not be matched to a case is unusable: it can never gate completion and
-- cannot be displayed against a case. Nothing wrote these rows, so in practice there are none.
DELETE FROM orientation_checklists WHERE case_id IS NULL;

ALTER TABLE orientation_checklists ALTER COLUMN case_id SET NOT NULL;

-- Cohorts are optional on cases (V8), so they cannot be mandatory here.
ALTER TABLE orientation_checklists ALTER COLUMN cohort_id DROP NOT NULL;

-- One day-of checklist per case.
ALTER TABLE orientation_checklists
    ADD CONSTRAINT uq_orientation_per_case UNIQUE (case_id);

ALTER TABLE orientation_checklists ADD CONSTRAINT chk_orientation_status CHECK (
    status IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')
);

CREATE INDEX idx_orientation_checklists_case_id ON orientation_checklists (case_id);
