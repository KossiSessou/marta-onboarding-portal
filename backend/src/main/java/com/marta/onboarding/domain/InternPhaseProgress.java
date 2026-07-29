package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.Priority;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "intern_phase_progress")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InternPhaseProgress extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intern_id", nullable = false)
    private User intern;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cohort_id", nullable = false)
    private Cohort cohort;

    @Column(name = "phase_number", nullable = false)
    private Integer phaseNumber;

    @Column(name = "phase_label", nullable = false, length = 50)
    private String phaseLabel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Priority priority = Priority.MEDIUM;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "task_total")
    @Builder.Default
    private Integer taskTotal = 0;

    @Column(name = "task_completed")
    @Builder.Default
    private Integer taskCompleted = 0;
}
