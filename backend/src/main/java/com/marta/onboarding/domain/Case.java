package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.CaseStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "cases")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Case extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "case_number", nullable = false, unique = true, length = 30)
    private String caseNumber;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private CaseStatus status = CaseStatus.OFFER_ACCEPTED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intern_id", nullable = false)
    private User intern;

    /** Optional — cohorts are deferred (§8), so a case must be creatable without one. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cohort_id")
    private Cohort cohort;

    @Column(name = "is_template")
    @Builder.Default
    private boolean isTemplate = false;

    // ── §1 Stage 1: what HR records when acceptance comes in ────────────────

    @Column(length = 255)
    private String school;

    @Column(length = 120)
    private String department;

    /** The anchor for all derived deadlines (§7.2). Never read this off the cohort. */
    @Column(name = "internship_start_date", nullable = false)
    private LocalDate internshipStartDate;

    @Column(name = "internship_end_date")
    private LocalDate internshipEndDate;

    /** The intern's supervisor (§2.2). Drives POC visibility and prep steps. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "poc_user_id")
    private User pocUser;

    @Column(name = "due_date")
    private Instant dueDate;

    @Column(name = "offer_accepted_at")
    private Instant offerAcceptedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    // No `assignments` collection: case_assignments is gone (V16). The assigned supervisor is
    // pocUser above — a single FK, matching §1 Stage 1's "assigned POC (if any)".

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<Task> tasks = new HashSet<>();

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<Document> documents = new HashSet<>();

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<Form> forms = new HashSet<>();

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<SignatureRequest> signatureRequests = new HashSet<>();

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<Reimbursement> reimbursements = new HashSet<>();
}
