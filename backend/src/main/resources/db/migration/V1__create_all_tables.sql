-- V1: Create all tables for MARTA Intern Onboarding Portal
-- Run order: enums handled via VARCHAR, UUIDs for PKs, audit columns

-- ============================================================
-- PROGRAMS
-- ============================================================
CREATE TABLE programs (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(100) NOT NULL UNIQUE,
    description   VARCHAR(500),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by    VARCHAR(320),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by    VARCHAR(320)
);

-- ============================================================
-- COHORTS
-- ============================================================
CREATE TABLE cohorts (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(100) NOT NULL UNIQUE,
    start_date    DATE NOT NULL,
    end_date      DATE NOT NULL,
    poc_id        UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by    VARCHAR(320),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by    VARCHAR(320)
);

-- ============================================================
-- USERS
-- ============================================================
CREATE TABLE users (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email                 VARCHAR(320) NOT NULL UNIQUE,
    name                  VARCHAR(255) NOT NULL,
    marta_id              VARCHAR(20) UNIQUE,
    role                  VARCHAR(20) NOT NULL DEFAULT 'INTERN',
    active                BOOLEAN NOT NULL DEFAULT true,
    activation_token      VARCHAR(255),
    password_hash         VARCHAR(255),
    assigned_cohort_id    UUID,
    assigned_intern_id    UUID,
    notification_opt_in   BOOLEAN NOT NULL DEFAULT true,
    parking_request_opt_in BOOLEAN NOT NULL DEFAULT false,
    needs_parking         BOOLEAN NOT NULL DEFAULT false,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            VARCHAR(320),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by            VARCHAR(320),
    CONSTRAINT fk_users_assigned_cohort FOREIGN KEY (assigned_cohort_id) REFERENCES cohorts(id),
    CONSTRAINT fk_users_assigned_intern FOREIGN KEY (assigned_intern_id) REFERENCES users(id)
);

ALTER TABLE cohorts
    ADD CONSTRAINT fk_cohorts_poc FOREIGN KEY (poc_id) REFERENCES users(id);

-- ============================================================
-- USER <-> PROGRAMS (M2M)
-- ============================================================
CREATE TABLE user_programs (
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    program_id  UUID NOT NULL REFERENCES programs(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, program_id)
);

-- ============================================================
-- USER <-> COHORTS (M2M)
-- ============================================================
CREATE TABLE user_cohorts (
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    cohort_id  UUID NOT NULL REFERENCES cohorts(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, cohort_id)
);

-- ============================================================
-- COHORT <-> PROGRAMS (M2M)
-- ============================================================
CREATE TABLE cohort_programs (
    cohort_id   UUID NOT NULL REFERENCES cohorts(id) ON DELETE CASCADE,
    program_id  UUID NOT NULL REFERENCES programs(id) ON DELETE CASCADE,
    PRIMARY KEY (cohort_id, program_id)
);

-- ============================================================
-- CASES
-- ============================================================
CREATE TABLE cases (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_number           VARCHAR(30) NOT NULL UNIQUE,
    title                 VARCHAR(255) NOT NULL,
    description           TEXT,
    status                VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    priority              VARCHAR(10) NOT NULL DEFAULT 'MEDIUM',
    intern_id             UUID NOT NULL REFERENCES users(id),
    cohort_id             UUID NOT NULL REFERENCES cohorts(id),
    is_template           BOOLEAN NOT NULL DEFAULT false,
    scheduled_for         TIMESTAMPTZ,
    scheduled_cron        VARCHAR(100),
    target_roles          VARCHAR(500),
    notify_intern         BOOLEAN NOT NULL DEFAULT true,
    notify_poc            BOOLEAN NOT NULL DEFAULT true,
    notify_service_desk   BOOLEAN NOT NULL DEFAULT false,
    notify_hr             BOOLEAN NOT NULL DEFAULT false,
    notify_trc            BOOLEAN NOT NULL DEFAULT false,
    reminder_offsets      VARCHAR(500),
    due_date              TIMESTAMPTZ,
    completed_at          TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by            VARCHAR(320),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by            VARCHAR(320)
);

-- ============================================================
-- CASE ASSIGNMENTS
-- ============================================================
CREATE TABLE case_assignments (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id        UUID NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    user_id        UUID NOT NULL REFERENCES users(id),
    active         BOOLEAN NOT NULL DEFAULT true,
    assigned_role  VARCHAR(20),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by     VARCHAR(320),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by     VARCHAR(320)
);

-- ============================================================
-- TASKS
-- ============================================================
CREATE TABLE tasks (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id      UUID NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    title        VARCHAR(255) NOT NULL,
    description  TEXT,
    status       VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    due_date     TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by   VARCHAR(320),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by   VARCHAR(320)
);

-- ============================================================
-- DOCUMENTS
-- ============================================================
CREATE TABLE documents (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id       UUID NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    type          VARCHAR(50) NOT NULL,
    label         VARCHAR(255) NOT NULL,
    direction     VARCHAR(10) NOT NULL DEFAULT 'OUTBOUND',
    storage_key   VARCHAR(500),
    mime_type     VARCHAR(100),
    file_size     BIGINT,
    required      BOOLEAN NOT NULL DEFAULT true,
    received      BOOLEAN NOT NULL DEFAULT false,
    approved      BOOLEAN NOT NULL DEFAULT false,
    notes         TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by    VARCHAR(320),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by    VARCHAR(320)
);

-- ============================================================
-- DOCUMENT TEMPLATES
-- ============================================================
CREATE TABLE document_templates (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name          VARCHAR(100) NOT NULL UNIQUE,
    description   VARCHAR(500),
    template_url  VARCHAR(500),
    active        BOOLEAN NOT NULL DEFAULT true,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by    VARCHAR(320),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by    VARCHAR(320)
);

-- ============================================================
-- PROGRAM <-> DOCUMENT TEMPLATES (M2M)
-- ============================================================
CREATE TABLE program_documents (
    program_id            UUID NOT NULL REFERENCES programs(id) ON DELETE CASCADE,
    document_template_id  UUID NOT NULL REFERENCES document_templates(id) ON DELETE CASCADE,
    PRIMARY KEY (program_id, document_template_id)
);

-- ============================================================
-- FORMS
-- ============================================================
CREATE TABLE forms (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id      UUID NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    form_type    VARCHAR(50) NOT NULL,
    title        VARCHAR(255) NOT NULL,
    data         JSONB,
    completed    BOOLEAN NOT NULL DEFAULT false,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by   VARCHAR(320),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by   VARCHAR(320)
);

-- ============================================================
-- SIGNATURE REQUESTS
-- ============================================================
CREATE TABLE signature_requests (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id         UUID NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    signature_type  VARCHAR(30) NOT NULL,
    signer_name     VARCHAR(255),
    signed          BOOLEAN NOT NULL DEFAULT false,
    signed_at       TIMESTAMPTZ,
    typed_name      VARCHAR(255),
    document_url    VARCHAR(500),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(320),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(320)
);

-- ============================================================
-- INTERN SIGNATURES
-- ============================================================
CREATE TABLE intern_signatures (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    intern_id     UUID NOT NULL REFERENCES users(id),
    type          VARCHAR(30) NOT NULL,
    signed        BOOLEAN NOT NULL DEFAULT false,
    signed_at     TIMESTAMPTZ,
    typed_name    VARCHAR(255),
    document_url  VARCHAR(500),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by    VARCHAR(320),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by    VARCHAR(320)
);

-- ============================================================
-- ORIENTATION CHECKLISTS
-- ============================================================
CREATE TABLE orientation_checklists (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    intern_id                UUID NOT NULL REFERENCES users(id),
    cohort_id                UUID NOT NULL REFERENCES cohorts(id),
    status                   VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    orientation_date         TIMESTAMPTZ,
    photo_taken              BOOLEAN NOT NULL DEFAULT false,
    badge_issued             BOOLEAN NOT NULL DEFAULT false,
    laptop_issued            BOOLEAN NOT NULL DEFAULT false,
    credentials_provisioned  BOOLEAN NOT NULL DEFAULT false,
    completed_at             TIMESTAMPTZ,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by               VARCHAR(320),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by               VARCHAR(320)
);

-- ============================================================
-- REIMBURSEMENTS
-- ============================================================
CREATE TABLE reimbursements (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id             UUID NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    intern_id           UUID NOT NULL REFERENCES users(id),
    status              VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    amount              NUMERIC(10,2) NOT NULL,
    description         VARCHAR(500),
    receipt_storage_key VARCHAR(500),
    reviewed_by         VARCHAR(320),
    reviewed_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(320),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(320)
);

-- ============================================================
-- NOTIFICATIONS
-- ============================================================
CREATE TABLE notifications (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title         VARCHAR(255) NOT NULL,
    message       TEXT,
    category      VARCHAR(30) NOT NULL,
    channel       VARCHAR(10) NOT NULL DEFAULT 'BOTH',
    read          BOOLEAN NOT NULL DEFAULT false,
    recipient_id  UUID NOT NULL,
    entity_type   VARCHAR(50),
    entity_id     UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by    VARCHAR(320),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by    VARCHAR(320)
);

-- ============================================================
-- USER <-> NOTIFICATIONS (M2M)
-- ============================================================
CREATE TABLE user_notifications (
    user_id          UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    notification_id  UUID NOT NULL REFERENCES notifications(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, notification_id)
);

-- ============================================================
-- DOCUMENT DOWNLOADS
-- ============================================================
CREATE TABLE document_downloads (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                UUID NOT NULL REFERENCES users(id),
    document_template_id   UUID NOT NULL REFERENCES document_templates(id),
    downloaded_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by             VARCHAR(320),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by             VARCHAR(320)
);

-- ============================================================
-- INTERN PHASE PROGRESS
-- ============================================================
CREATE TABLE intern_phase_progress (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    intern_id      UUID NOT NULL REFERENCES users(id),
    cohort_id      UUID NOT NULL REFERENCES cohorts(id),
    phase_number   INTEGER NOT NULL,
    phase_label    VARCHAR(50) NOT NULL,
    priority       VARCHAR(10) NOT NULL DEFAULT 'MEDIUM',
    started_at     TIMESTAMPTZ,
    completed_at   TIMESTAMPTZ,
    task_total     INTEGER NOT NULL DEFAULT 0,
    task_completed INTEGER NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by     VARCHAR(320),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by     VARCHAR(320),
    UNIQUE (intern_id, cohort_id, phase_number)
);

-- ============================================================
-- INDEXES
-- ============================================================
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_active ON users(active);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_cases_intern_id ON cases(intern_id);
CREATE INDEX idx_cases_cohort_id ON cases(cohort_id);
CREATE INDEX idx_cases_status ON cases(status);
CREATE INDEX idx_cases_is_template ON cases(is_template);
CREATE INDEX idx_tasks_case_id ON tasks(case_id);
CREATE INDEX idx_tasks_status ON tasks(status);
CREATE INDEX idx_tasks_due_date ON tasks(due_date);
CREATE INDEX idx_documents_case_id ON documents(case_id);
CREATE INDEX idx_forms_case_id ON forms(case_id);
CREATE INDEX idx_signature_requests_case_id ON signature_requests(case_id);
CREATE INDEX idx_intern_signatures_intern_id ON intern_signatures(intern_id);
CREATE INDEX idx_orientation_checklists_intern_id ON orientation_checklists(intern_id);
CREATE INDEX idx_reimbursements_intern_id ON reimbursements(intern_id);
CREATE INDEX idx_reimbursements_status ON reimbursements(status);
CREATE INDEX idx_notifications_recipient_id ON notifications(recipient_id);
CREATE INDEX idx_notifications_read ON notifications(read);
CREATE INDEX idx_case_assignments_case_id ON case_assignments(case_id);
CREATE INDEX idx_case_assignments_user_id ON case_assignments(user_id);
CREATE INDEX idx_document_downloads_user_id ON document_downloads(user_id);
CREATE INDEX idx_intern_phase_progress_intern_id ON intern_phase_progress(intern_id);
