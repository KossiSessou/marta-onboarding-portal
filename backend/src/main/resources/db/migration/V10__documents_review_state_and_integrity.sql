-- V10: Give documents a review state machine and file integrity columns.
--
-- specs.md §7 carries forward "versioned resubmission, is_current flag, mandatory comment on
-- reject/correction. The correction cycle is real and interns hit it." The table had two
-- booleans (received, approved) and a free-text notes field, so:
--   * Rejection was not expressible — approved=false is indistinguishable from "not reviewed".
--   * Resubmission overwrote storage_key, orphaning the old blob and losing the trail.
--   * §7's upload pipeline (sha256, magic-byte sniffing, ScanStatus seam) had nowhere to land.
--
-- Additive on purpose. received/approved stay for now so DocumentService keeps working; the
-- service migrates onto `status` in a later phase, and they get dropped then.

ALTER TABLE documents ADD COLUMN status               VARCHAR(24) NOT NULL DEFAULT 'PENDING_UPLOAD';
ALTER TABLE documents ADD COLUMN version              INT NOT NULL DEFAULT 1;
ALTER TABLE documents ADD COLUMN is_current           BOOLEAN NOT NULL DEFAULT true;
-- VARCHAR, not CHAR: bpchar space-pads to the declared width, which would break equality
-- comparison on a hex digest.
ALTER TABLE documents ADD COLUMN sha256               VARCHAR(64);
ALTER TABLE documents ADD COLUMN original_filename    VARCHAR(255);
ALTER TABLE documents ADD COLUMN scan_status          VARCHAR(16) NOT NULL DEFAULT 'PENDING';
ALTER TABLE documents ADD COLUMN reviewed_by_user_id  UUID REFERENCES users(id);
ALTER TABLE documents ADD COLUMN reviewed_at          TIMESTAMPTZ;
ALTER TABLE documents ADD COLUMN review_comment       TEXT;

-- Derive the initial state from the booleans. Note the information loss this exposes: a
-- rejected document and a never-reviewed one were both approved=false, so everything
-- uploaded-but-unapproved can only become UNDER_REVIEW.
UPDATE documents SET status = 'APPROVED'      WHERE approved = true;
UPDATE documents SET status = 'UNDER_REVIEW'  WHERE approved = false AND received = true;
UPDATE documents SET status = 'PENDING_UPLOAD' WHERE received = false;

ALTER TABLE documents ADD CONSTRAINT chk_documents_status CHECK (
    status IN ('PENDING_UPLOAD', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'CORRECTION_REQUESTED')
);

-- §8: "Keep the enum and the PENDING default so the seam exists. No scanner in v1."
ALTER TABLE documents ADD CONSTRAINT chk_documents_scan_status CHECK (
    scan_status IN ('PENDING', 'CLEAN', 'INFECTED', 'FAILED')
);

-- A rejection or correction request must carry a reason (§5.4, carried into §7). Enforced at
-- the database so no code path can bypass it.
ALTER TABLE documents ADD CONSTRAINT chk_documents_review_comment_required CHECK (
    status NOT IN ('REJECTED', 'CORRECTION_REQUESTED')
    OR (review_comment IS NOT NULL AND length(trim(review_comment)) > 0)
);

-- Exactly one live version per (case, document type). Resubmission inserts a new row with
-- version = max + 1 and flips is_current, rather than overwriting.
CREATE UNIQUE INDEX uq_document_current_per_case_type
    ON documents (case_id, type) WHERE is_current = true;

CREATE INDEX idx_documents_status ON documents (status);
CREATE INDEX idx_documents_sha256 ON documents (sha256);
