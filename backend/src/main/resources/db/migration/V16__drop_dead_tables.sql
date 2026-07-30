-- V16: Drop tables nothing reads or writes.
--
-- Each of these was created by V1 and never used by any code path. They are removed rather than
-- left in place because a dead table with a plausible name is worse than no table: the next person
-- to need "who downloaded this document" or "who is assigned to this case" would reasonably assume
-- these were the answer.

-- case_assignments: the POC-assignment table. No service ever inserted a row and no migration
-- seeded one, so Authorizer.isAssignedTo() always returned false and every POC permission denied.
-- §1 Stage 1 records a single "assigned POC", so cases.poc_user_id (V8) is the model.
DROP TABLE IF EXISTS case_assignments;

-- document_downloads: modelled a user fetching a blank *template*, not access to an intern's
-- uploaded PII, and was never written to. Document access is recorded in audit_log, which is
-- append-only at the database.
DROP TABLE IF EXISTS document_downloads;

-- intern_phase_progress: no row was ever created, so the phase stepper had no data source. Phase is
-- derived from cases.status instead.
DROP TABLE IF EXISTS intern_phase_progress;
