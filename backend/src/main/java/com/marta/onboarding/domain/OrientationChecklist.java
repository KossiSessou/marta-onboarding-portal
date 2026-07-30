package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.OrientationStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orientation_checklists")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrientationChecklist extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intern_id", nullable = false)
    private User intern;

    /**
     * The case this checklist belongs to (V14).
     *
     * Previously keyed only on (intern, cohort), while the §5.2 date selection is keyed on the
     * case — so nothing joined a checklist to the chosen date, and BR-08/BR-09 could not be
     * enforced.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private Case caseEntity;

    @ManyToOne(fetch = FetchType.LAZY)
    /** Optional — cohorts are deferred (§8) and nullable on the case. */
    @JoinColumn(name = "cohort_id")
    private Cohort cohort;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private OrientationStatus status = OrientationStatus.NOT_STARTED;

    @Column(name = "orientation_date")
    private Instant orientationDate;

    @Column(name = "photo_taken")
    @Builder.Default
    private boolean photoTaken = false;

    @Column(name = "badge_issued")
    @Builder.Default
    private boolean badgeIssued = false;

    @Column(name = "laptop_issued")
    @Builder.Default
    private boolean laptopIssued = false;

    @Column(name = "credentials_provisioned")
    @Builder.Default
    private boolean credentialsProvisioned = false;

    @Column(name = "completed_at")
    private Instant completedAt;
}
