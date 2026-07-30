-- V2: Reference data for MARTA Intern Onboarding Portal
--
-- REFERENCE DATA ONLY. This migration runs in every environment, including production, so
-- it must never create user accounts, credentials, or sample cases. Dev logins live in
-- DevDataSeeder (@Profile("dev")), which uses the real PasswordEncoder and a password
-- supplied by DEV_SEED_PASSWORD rather than a hash committed to the repo.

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
