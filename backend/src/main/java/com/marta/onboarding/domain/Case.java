package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.CaseStatus;
import com.marta.onboarding.domain.enums.Priority;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Priority priority = Priority.MEDIUM;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intern_id", nullable = false)
    private User intern;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cohort_id", nullable = false)
    private Cohort cohort;

    @Column(name = "is_template")
    @Builder.Default
    private boolean isTemplate = false;

    @Column(name = "scheduled_for")
    private Instant scheduledFor;

    @Column(name = "scheduled_cron", length = 100)
    private String scheduledCron;

    @Column(name = "target_roles", length = 500)
    private String targetRoles;

    @Column(name = "notify_intern")
    @Builder.Default
    private boolean notifyIntern = true;

    @Column(name = "notify_poc")
    @Builder.Default
    private boolean notifyPoc = true;

    @Column(name = "notify_service_desk")
    @Builder.Default
    private boolean notifyServiceDesk = false;

    @Column(name = "notify_hr")
    @Builder.Default
    private boolean notifyHr = false;

    @Column(name = "reminder_offsets", length = 500)
    private String reminderOffsets;

    @Column(name = "due_date")
    private Instant dueDate;

    @Column(name = "offer_accepted_at")
    private Instant offerAcceptedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @OneToMany(mappedBy = "caseEntity", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<CaseAssignment> assignments = new HashSet<>();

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
