-- V12: Give users a real lifecycle state and stop activation and password reset sharing a
-- single token column.
--
-- specs.md §7.1 carries the activation flow forward verbatim: "8-char single-use code, 14-day
-- expiry, INVITED → ACTIVE." None of the three held:
--   * No expiry column at all, so activation tokens were valid forever.
--   * Tokens were full UUIDs, not 8-char codes.
--   * No INVITED state — just boolean `active`, set true for everyone at creation, with
--     password_hash IS NULL standing in for "not yet activated". The admin UI's "Pending"
--     branch was therefore dead code.
--   * forgotPassword wrote its reset token into `activation_token`, and both flows looked up
--     by the same column. So a reset token worked on /activate (and set active = true), and
--     requesting a reset silently destroyed a pending activation.

ALTER TABLE users ADD COLUMN user_status           VARCHAR(16) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE users ADD COLUMN activation_code       VARCHAR(64);
ALTER TABLE users ADD COLUMN activation_expires_at TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN reset_token           VARCHAR(64);
ALTER TABLE users ADD COLUMN reset_expires_at      TIMESTAMPTZ;

-- Derive the lifecycle state from the sentinel it replaces.
UPDATE users SET user_status = 'INVITED'  WHERE password_hash IS NULL;
UPDATE users SET user_status = 'DISABLED' WHERE active = false AND password_hash IS NOT NULL;

-- Carry pending activations across. Column is 64 wide so legacy UUID tokens still fit; newly
-- issued codes are 8 chars. Existing tokens had no expiry, so grant the §7.1 window from now.
UPDATE users
SET activation_code = activation_token,
    activation_expires_at = now() + INTERVAL '14 days'
WHERE activation_token IS NOT NULL
  AND password_hash IS NULL;

-- Anything left in activation_token belonged to an already-activated account, which means it
-- was a password-reset token wearing the wrong hat. Move it to the column it belongs in.
UPDATE users
SET reset_token = activation_token,
    reset_expires_at = now() + INTERVAL '1 hour'
WHERE activation_token IS NOT NULL
  AND password_hash IS NOT NULL;

ALTER TABLE users DROP COLUMN activation_token;

ALTER TABLE users ADD CONSTRAINT chk_users_user_status CHECK (
    user_status IN ('INVITED', 'ACTIVE', 'DISABLED')
);

ALTER TABLE users ADD CONSTRAINT chk_users_role CHECK (
    role IN ('INTERN', 'HR', 'SERVICE_DESK', 'POC', 'ADMIN')
);

-- Single-use lookups, and a code must not be reachable by two accounts at once.
CREATE UNIQUE INDEX uq_users_activation_code ON users (activation_code) WHERE activation_code IS NOT NULL;
CREATE UNIQUE INDEX uq_users_reset_token     ON users (reset_token)     WHERE reset_token IS NOT NULL;
CREATE INDEX idx_users_user_status ON users (user_status);
