package com.marta.onboarding.dto.cases;

import com.marta.onboarding.domain.enums.CaseStatus;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.TaskStatus;
import com.marta.onboarding.dto.readiness.Readiness;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * The wide, PII-free view of a case — §3.1's {@code CASE_VIEW_PROGRESS}.
 *
 * §3.1: "Progress view means: phase, step completion, who is blocking, dates. It does **not**
 * include document contents, form contents, date of birth, home address, or personal email."
 *
 * Deliberately absent: school, personal email, document labels beyond a step name, form contents.
 * Intern name and department are included because §4's queue and card views name the intern, and
 * §10 #5 requires any role to see whose case it is.
 *
 * The two actions existed in the policy enum from the start, but there was no progress endpoint
 * and no progress screen — so Service Desk could list every case and open none of them.
 */
@Data
@Builder
public class CaseProgressResponse {

    private UUID id;
    private String caseNumber;
    private String internName;
    private String department;
    private CaseStatus status;
    private LocalDate internshipStartDate;
    private LocalDate internshipEndDate;

    /** Who to chase — name only, no contact details. */
    private String pocName;

    private LocalDate onboardingDate;
    private String onboardingLocation;

    /** §10 #6: named blockers, not a bare percentage. */
    private Readiness readiness;

    private List<StepProgress> steps;

    @Data
    @Builder
    public static class StepProgress {
        private UUID id;
        private String code;
        private String title;
        private Role ownerRole;
        private TaskStatus status;
        private boolean blocking;
        private boolean waived;
        private Instant dueDate;
        private boolean overdue;
        /** Service Desk's working notes are operational, not personal. */
        private String notes;
    }
}
