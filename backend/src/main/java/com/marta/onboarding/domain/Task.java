package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.TaskStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Task extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private Case caseEntity;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    /**
     * Stable identity for seeded/derived steps, e.g. IT_REQUEST_LAPTOP (§5.5). Null for
     * ad-hoc tasks. Unique per case — never key off `title`.
     */
    @Column(length = 64)
    private String code;

    /** Who owns this step (§5.5). Drives the Service Desk queue and MARK_SETUP / MARK_PREP. */
    @Enumerated(EnumType.STRING)
    @Column(name = "owner_role", nullable = false, length = 20)
    @Builder.Default
    private Role ownerRole = Role.INTERN;

    /** Optional narrowing to one person; owner_role alone is enough for the queue. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_user_id")
    private User ownerUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TaskStatus status = TaskStatus.NOT_STARTED;

    /** BR-07 counts blocking steps only; non-blocking ones never hold up readiness. */
    @Column(nullable = false)
    @Builder.Default
    private boolean blocking = true;

    /** BR-07: "all blocking steps complete **or waived**". */
    @Column(nullable = false)
    @Builder.Default
    private boolean waived = false;

    @Column(name = "waived_reason", columnDefinition = "text")
    private String waivedReason;

    /** §4: the Service Desk queue needs a notes field. */
    @Column(columnDefinition = "text")
    private String notes;

    @Column(name = "due_date")
    private Instant dueDate;

    @Column(name = "completed_at")
    private Instant completedAt;

    /** BR-07: a step stops blocking once it is complete or explicitly waived. */
    public boolean isSatisfied() {
        return status == TaskStatus.COMPLETED || waived;
    }
}
