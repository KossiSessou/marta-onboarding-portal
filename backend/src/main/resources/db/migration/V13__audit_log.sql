-- V13: Append-only audit log.
--
-- BR-11: "Every state-changing action writes exactly one audit row." §7 requires it
-- append-only, readable by HR and ADMIN. None of this existed — there was no audit table and
-- no audit entity. The `Auditable` base class supplies created_at/created_by/updated_at
-- columns on the mutated row, which is last-writer-wins metadata: the opposite of a history.
--
-- Consequence: every place the spec says "audited" — the HR date override (§5.2), the BR-03
-- deadline shift, case withdrawal (BR-10), user creation — had nothing behind it, and
-- Action.AUDIT_VIEW pointed at no endpoint.

CREATE TABLE audit_log (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    occurred_at    TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- Who. Nullable because scheduled jobs act without a principal.
    actor_user_id  UUID REFERENCES users(id),
    actor_email    VARCHAR(320),
    actor_role     VARCHAR(20),

    -- What. `action` is free text rather than an enum so adding an audited operation never
    -- requires a migration.
    action         VARCHAR(64) NOT NULL,
    entity_type    VARCHAR(50) NOT NULL,
    entity_id      UUID,

    -- Denormalised so the per-case audit view is a single indexed lookup.
    case_id        UUID REFERENCES cases(id) ON DELETE SET NULL,

    summary        VARCHAR(500) NOT NULL,
    -- Before/after values, reasons, and anything else worth keeping. JSONB so it stays
    -- queryable without another schema change.
    details        JSONB
);

CREATE INDEX idx_audit_log_case_id ON audit_log (case_id, occurred_at DESC);
CREATE INDEX idx_audit_log_actor ON audit_log (actor_user_id, occurred_at DESC);
CREATE INDEX idx_audit_log_entity ON audit_log (entity_type, entity_id);
CREATE INDEX idx_audit_log_occurred_at ON audit_log (occurred_at DESC);

-- Append-only, enforced rather than documented. The application role may INSERT and SELECT;
-- UPDATE and DELETE are rejected by a trigger, so a bug or a compromised account cannot
-- rewrite history. Revoking table privileges instead would depend on which role the app
-- connects as, which varies by environment; a trigger holds regardless.
CREATE OR REPLACE FUNCTION audit_log_is_append_only() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only (attempted %)', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_log_no_update
    BEFORE UPDATE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION audit_log_is_append_only();

CREATE TRIGGER trg_audit_log_no_delete
    BEFORE DELETE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION audit_log_is_append_only();
