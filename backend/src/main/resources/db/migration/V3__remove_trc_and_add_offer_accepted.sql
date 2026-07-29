-- V3: Remove TRC role, add offerAcceptedAt to cases, fix case statuses
-- Spec §2.1: TRC is not a role. §5.3: keep offerAcceptedAt. §9.1: phase-based statuses.

-- 1. Migrate TRC users to SERVICE_DESK (§5.4)
UPDATE users SET role = 'SERVICE_DESK' WHERE role = 'TRC';

-- 2. Drop notify_trc column from cases (§5.4)
ALTER TABLE cases DROP COLUMN IF EXISTS notify_trc;

-- 3. Add offerAcceptedAt to cases (BR-01: required at creation)
ALTER TABLE cases ADD COLUMN offer_accepted_at TIMESTAMPTZ;

-- 4. Update existing cases to have a phase-based status
--    Map old statuses to new phases: OPEN → OFFER_ACCEPTED, IN_PROGRESS → DOCUMENTS, RESOLVED/CLOSED → COMPLETE
UPDATE cases SET status = 'OFFER_ACCEPTED' WHERE status = 'OPEN';
UPDATE cases SET status = 'DOCUMENTS' WHERE status = 'IN_PROGRESS';
UPDATE cases SET status = 'COMPLETE' WHERE status IN ('RESOLVED', 'CLOSED');

-- 5. Set offerAcceptedAt for existing cases that now have OFFER_ACCEPTED or later status
UPDATE cases SET offer_accepted_at = created_at WHERE offer_accepted_at IS NULL AND status != 'WITHDRAWN';
