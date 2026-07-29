-- V4: Onboarding date options/selections and onboarding videos/progress
-- Spec §5.1: OnboardingVideo + VideoProgress. §5.2: OnboardingDateOption + OnboardingDateSelection.

-- 1. Onboarding date options (§5.2)
CREATE TABLE onboarding_date_options (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    location VARCHAR(255) NOT NULL,
    capacity INT NOT NULL DEFAULT 30,
    is_published BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. Onboarding date selections (§5.2)
CREATE TABLE onboarding_date_selections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id UUID NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    option_id UUID NOT NULL REFERENCES onboarding_date_options(id),
    selected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    selected_by_user_id UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_selection_per_case UNIQUE (case_id)
);

CREATE INDEX idx_selections_option ON onboarding_date_selections(option_id);

-- 3. Onboarding videos (§5.1)
CREATE TABLE onboarding_videos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    url VARCHAR(500) NOT NULL,
    duration_seconds INT,
    is_required BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 4. Video progress (§5.1)
CREATE TABLE video_progress (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    case_id UUID NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
    video_code VARCHAR(50) NOT NULL,
    watched_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    last_position_seconds INT DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_video_per_case UNIQUE (case_id, video_code)
);

CREATE INDEX idx_video_progress_case ON video_progress(case_id);

-- 5. Seed default onboarding videos
INSERT INTO onboarding_videos (code, title, description, url, duration_seconds, is_required, sort_order) VALUES
    ('WELCOME_MARTA', 'Welcome to MARTA Technology', 'Introduction to MARTA Technology and the internship program', '/videos/welcome-marta.mp4', 300, TRUE, 1),
    ('SAFETY_COMPLIANCE', 'Safety & Compliance', 'Workplace safety training and compliance requirements', '/videos/safety-compliance.mp4', 600, TRUE, 2),
    ('IT_SECURITY', 'IT Security Awareness', 'Information security policies and best practices', '/videos/it-security.mp4', 450, TRUE, 3),
    ('BUILDING_ACCESS', 'Building Access & Protocols', 'Building access procedures, badge usage, and facility protocols', '/videos/building-access.mp4', 240, TRUE, 4),
    ('BENEFITS_OVERVIEW', 'Benefits Overview', 'Overview of intern benefits, parking, and resources', '/videos/benefits-overview.mp4', 360, FALSE, 5);

-- 6. Seed onboarding date options for Summer 2026 cohort
INSERT INTO onboarding_date_options (session_date, start_time, end_time, location, capacity, is_published) VALUES
    ('2026-05-18', '09:00', '12:00', 'MARTA HQ, Room 200', 15, TRUE),
    ('2026-05-19', '09:00', '12:00', 'MARTA HQ, Room 200', 15, TRUE),
    ('2026-05-20', '13:00', '16:00', 'MARTA HQ, Room 200', 10, TRUE);
