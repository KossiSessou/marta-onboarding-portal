-- V7: Backfill setup tasks and notifications for existing cases

-- Create 4 setup tasks (BR-04) for each existing case that doesn't have them
-- IT_REQUEST_LAPTOP (-7 days from case created_at)
INSERT INTO tasks (id, case_id, title, description, status, due_date, created_at, updated_at, created_by, updated_by)
SELECT gen_random_uuid(), c.id, 'Submit IT Laptop Request',
    'Submit laptop request via ServiceNow for your onboarding equipment',
    'NOT_STARTED',
    c.created_at - INTERVAL '7 days',
    c.created_at, c.updated_at, c.created_by, c.updated_by
FROM cases c
WHERE c.is_template = false
AND NOT EXISTS (SELECT 1 FROM tasks t WHERE t.case_id = c.id AND t.title = 'Submit IT Laptop Request');

-- IT_ACTIVATE_WORK_EMAIL
INSERT INTO tasks (id, case_id, title, description, status, due_date, created_at, updated_at, created_by, updated_by)
SELECT gen_random_uuid(), c.id, 'Activate Work Email',
    'Activate your MARTA work email account',
    'NOT_STARTED',
    c.created_at - INTERVAL '7 days',
    c.created_at, c.updated_at, c.created_by, c.updated_by
FROM cases c
WHERE c.is_template = false
AND NOT EXISTS (SELECT 1 FROM tasks t WHERE t.case_id = c.id AND t.title = 'Activate Work Email');

-- IT_SUBMIT_BREEZE_CARD_REQUEST
INSERT INTO tasks (id, case_id, title, description, status, due_date, created_at, updated_at, created_by, updated_by)
SELECT gen_random_uuid(), c.id, 'Submit Breeze Card Request',
    'Submit Breeze transit card request',
    'NOT_STARTED',
    c.created_at - INTERVAL '7 days',
    c.created_at, c.updated_at, c.created_by, c.updated_by
FROM cases c
WHERE c.is_template = false
AND NOT EXISTS (SELECT 1 FROM tasks t WHERE t.case_id = c.id AND t.title = 'Submit Breeze Card Request');

-- HR_APPLY_FOR_BADGE
INSERT INTO tasks (id, case_id, title, description, status, due_date, created_at, updated_at, created_by, updated_by)
SELECT gen_random_uuid(), c.id, 'Apply for Badge',
    'Submit badge application for building access',
    'NOT_STARTED',
    c.created_at - INTERVAL '5 days',
    c.created_at, c.updated_at, c.created_by, c.updated_by
FROM cases c
WHERE c.is_template = false
AND NOT EXISTS (SELECT 1 FROM tasks t WHERE t.case_id = c.id AND t.title = 'Apply for Badge');
