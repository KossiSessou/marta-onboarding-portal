package com.marta.onboarding.policy;

/**
 * Authorization actions mirroring specs.md §3 permission matrix row-for-row.
 * Each constant maps to one capability; tests can enumerate the matrix directly.
 */
public enum Action {
    CASE_VIEW_PROGRESS,
    CASE_VIEW_DETAIL,
    CASE_CREATE,
    CASE_EDIT,
    CASE_COMPLETE,
    DOCUMENT_UPLOAD,
    DOCUMENT_REVIEW,
    DOCUMENT_DELETE,
    FORM_SUBMIT,
    FORM_VIEW,
    WATCH_VIDEO,
    SELECT_DATE,
    PUBLISH_DATE,
    TASK_VIEW,
    TASK_CREATE,
    TASK_UPDATE,
    TASK_DELETE,
    MARK_SETUP,
    MARK_PREP,
    RECORD_BADGE,
    RECORD_DAY_OF,
    SIGNATURE_CAPTURE_HR,
    SIGNATURE_SIGN_AS_INTERN,
    // ORIENTATION_SCHEDULE and ORIENTATION_RECORD are gone. The first described HR assigning
    // interns to sessions, which §5.2 inverts — HR publishes options (PUBLISH_DATE) and the
    // intern selects (SELECT_DATE). The second duplicated RECORD_DAY_OF: two actions, one
    // concept, both guarding the same day-of checklist.
    REIMBURSEMENT_SUBMIT,
    REIMBURSEMENT_APPROVE,
    USER_MANAGE,
    /**
     * Create an INTERN account and issue its activation code — §1 Stage 1, step 4.
     *
     * Deliberately narrower than USER_MANAGE, which §3 reserves for ADMIN. HR must be able to
     * invite an intern without also being able to create an ADMIN.
     */
    INTERN_INVITE,
    AUDIT_VIEW
}
