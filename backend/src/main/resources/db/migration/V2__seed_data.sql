-- V2: Seed data for MARTA Intern Onboarding Portal

-- Programs
INSERT INTO programs (id, name, description) VALUES
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567801', 'Technology Internship', 'MARTA Technology department internship program'),
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567802', 'Operations Internship', 'MARTA Operations department internship program'),
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567803', 'Finance Internship', 'MARTA Finance department internship program');

-- Document Templates
INSERT INTO document_templates (id, name, description, template_url) VALUES
    ('b1b2c3d4-e5f6-7890-abcd-ef1234567801', 'Enrollment Verification', 'Current semester enrollment verification letter', '/templates/enrollment_verification.pdf'),
    ('b1b2c3d4-e5f6-7890-abcd-ef1234567802', 'University Internship Agreement', 'Agreement between university and MARTA', '/templates/internship_agreement.pdf'),
    ('b1b2c3d4-e5f6-7890-abcd-ef1234567803', 'Unofficial Transcript', 'Unofficial academic transcript', '/templates/transcript.pdf'),
    ('b1b2c3d4-e5f6-7890-abcd-ef1234567804', 'Work Authorization', 'I-9 or CPT/OPT authorization document', '/templates/work_auth.pdf'),
    ('b1b2c3d4-e5f6-7890-abcd-ef1234567805', 'Learning Objectives', 'Internship learning objectives form', '/templates/learning_objectives.pdf');

-- Cohorts
INSERT INTO cohorts (id, name, start_date, end_date) VALUES
    ('c1b2c3d4-e5f6-7890-abcd-ef1234567801', 'Summer 2026', '2026-05-18', '2026-08-07'),
    ('c1b2c3d4-e5f6-7890-abcd-ef1234567802', 'Fall 2026', '2026-08-24', '2026-12-11');

-- Users (passwords are bcrypt hashes of 'password123')
INSERT INTO users (id, email, name, marta_id, role, active, password_hash) VALUES
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567801', 'admin@marta.com', 'System Admin', 'MARTA001', 'ADMIN', true, '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567802', 'hr@marta.com', 'HR Director', 'MARTA002', 'HR', true, '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567803', 'servicedesk@marta.com', 'Service Desk Lead', 'MARTA003', 'SERVICE_DESK', true, '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567804', 'trc@marta.com', 'TRC Coordinator', 'MARTA004', 'TRC', true, '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567805', 'poc@marta.com', 'Program Coordinator', 'MARTA005', 'POC', true, '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567806', 'intern1@example.com', 'Alice Johnson', NULL, 'INTERN', true, '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567807', 'intern2@example.com', 'Bob Smith', NULL, 'INTERN', true, '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy');

-- User-Program relationships
INSERT INTO user_programs (user_id, program_id) VALUES
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567806', 'a1b2c3d4-e5f6-7890-abcd-ef1234567801'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567807', 'a1b2c3d4-e5f6-7890-abcd-ef1234567801');

-- User-Cohort relationships
INSERT INTO user_cohorts (user_id, cohort_id) VALUES
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567806', 'c1b2c3d4-e5f6-7890-abcd-ef1234567801'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567807', 'c1b2c3d4-e5f6-7890-abcd-ef1234567801'),
    ('d1b2c3d4-e5f6-7890-abcd-ef1234567805', 'c1b2c3d4-e5f6-7890-abcd-ef1234567801');

-- Cohort-Program relationships
INSERT INTO cohort_programs (cohort_id, program_id) VALUES
    ('c1b2c3d4-e5f6-7890-abcd-ef1234567801', 'a1b2c3d4-e5f6-7890-abcd-ef1234567801');

-- Program-DocumentTemplate relationships
INSERT INTO program_documents (program_id, document_template_id) VALUES
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567801', 'b1b2c3d4-e5f6-7890-abcd-ef1234567801'),
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567801', 'b1b2c3d4-e5f6-7890-abcd-ef1234567802'),
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567801', 'b1b2c3d4-e5f6-7890-abcd-ef1234567803'),
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567801', 'b1b2c3d4-e5f6-7890-abcd-ef1234567804'),
    ('a1b2c3d4-e5f6-7890-abcd-ef1234567801', 'b1b2c3d4-e5f6-7890-abcd-ef1234567805');

-- Sample Cases
INSERT INTO cases (id, case_number, title, description, status, priority, intern_id, cohort_id, is_template, due_date) VALUES
    ('e1b2c3d4-e5f6-7890-abcd-ef1234567801', 'ONB-2026-0001', 'Welcome Onboarding', 'Initial onboarding case for Alice Johnson', 'IN_PROGRESS', 'HIGH', 'd1b2c3d4-e5f6-7890-abcd-ef1234567806', 'c1b2c3d4-e5f6-7890-abcd-ef1234567801', false, '2026-05-25T23:59:59Z'),
    ('e1b2c3d4-e5f6-7890-abcd-ef1234567802', 'ONB-2026-0002', 'Welcome Onboarding', 'Initial onboarding case for Bob Smith', 'OPEN', 'HIGH', 'd1b2c3d4-e5f6-7890-abcd-ef1234567807', 'c1b2c3d4-e5f6-7890-abcd-ef1234567801', false, '2026-05-25T23:59:59Z'),
    ('e1b2c3d4-e5f6-7890-abcd-ef1234567803', 'TPL-001', 'Standard Onboarding Template', 'Template for standard onboarding workflow', 'OPEN', 'MEDIUM', 'd1b2c3d4-e5f6-7890-abcd-ef1234567806', 'c1b2c3d4-e5f6-7890-abcd-ef1234567801', true, NULL);

-- Tasks
INSERT INTO tasks (id, case_id, title, description, status, due_date) VALUES
    ('f1b2c3d4-e5f6-7890-abcd-ef1234567801', 'e1b2c3d4-e5f6-7890-abcd-ef1234567801', 'Complete enrollment verification', 'Upload current semester enrollment verification', 'IN_PROGRESS', '2026-05-20T23:59:59Z'),
    ('f1b2c3d4-e5f6-7890-abcd-ef1234567802', 'e1b2c3d4-e5f6-7890-abcd-ef1234567801', 'Sign internship agreement', 'Review and sign the university internship agreement', 'NOT_STARTED', '2026-05-22T23:59:59Z'),
    ('f1b2c3d4-e5f6-7890-abcd-ef1234567803', 'e1b2c3d4-e5f6-7890-abcd-ef1234567801', 'Upload unofficial transcript', 'Provide unofficial academic transcript', 'NOT_STARTED', '2026-05-22T23:59:59Z');

-- Documents
INSERT INTO documents (id, case_id, type, label, direction, required, received) VALUES
    ('aa12c3d4-e5f6-7890-abcd-ef1234567801', 'e1b2c3d4-e5f6-7890-abcd-ef1234567801', 'ENROLLMENT_VERIFICATION', 'Enrollment Verification', 'INBOUND', true, false),
    ('aa12c3d4-e5f6-7890-abcd-ef1234567802', 'e1b2c3d4-e5f6-7890-abcd-ef1234567801', 'UNIVERSITY_INTERNSHIP_AGREEMENT', 'University Internship Agreement', 'INBOUND', true, false),
    ('aa12c3d4-e5f6-7890-abcd-ef1234567803', 'e1b2c3d4-e5f6-7890-abcd-ef1234567801', 'UNOFFICIAL_TRANSCRIPT', 'Unofficial Transcript', 'INBOUND', true, false);
