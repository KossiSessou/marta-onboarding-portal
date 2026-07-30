-- V15: Allocate case numbers from a sequence.
--
-- generateCaseNumber() was `count() + 1`, under no lock. Two concurrent creations produced the same
-- number and one blew up on the unique constraint, and after any deletion numbers were silently
-- reused — so ONB-2026-0007 could refer to two different interns over time.

CREATE SEQUENCE case_number_seq AS BIGINT START WITH 1 INCREMENT BY 1;

-- Start above whatever already exists so no historical number is reissued.
SELECT setval('case_number_seq', GREATEST(
    (SELECT count(*) FROM cases),
    (SELECT coalesce(max(nullif(regexp_replace(case_number, '^.*-', ''), '')::BIGINT), 0)
     FROM cases WHERE case_number ~ '^ONB-[0-9]{4}-[0-9]+$')
) + 1, false);
