package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(nullable = false, unique = true, length = 320)
    private String email;

    @Column(nullable = false)
    private String name;

    @Column(name = "marta_id", unique = true, length = 20)
    private String martaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Role role = Role.INTERN;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    /** §7.1 lifecycle. Prefer this over {@link #active}, which it supersedes. */
    @Enumerated(EnumType.STRING)
    @Column(name = "user_status", nullable = false, length = 16)
    @Builder.Default
    private UserStatus userStatus = UserStatus.ACTIVE;

    // Activation and password reset are separate credentials with separate lifetimes. Sharing
    // one column made a reset token usable on /activate — which also set active = true — and
    // made "resend activation" silently invalidate a pending reset.

    /** 8-char single-use code (§7.1). Cleared on use. */
    @Column(name = "activation_code", length = 64)
    private String activationCode;

    @Column(name = "activation_expires_at")
    private Instant activationExpiresAt;

    @Column(name = "reset_token", length = 64)
    private String resetToken;

    @Column(name = "reset_expires_at")
    private Instant resetExpiresAt;

    @Column(name = "password_hash")
    private String passwordHash;

    public boolean hasUsableActivationCode(Instant now) {
        return activationCode != null
            && activationExpiresAt != null
            && activationExpiresAt.isAfter(now);
    }

    public boolean hasUsableResetToken(Instant now) {
        return resetToken != null
            && resetExpiresAt != null
            && resetExpiresAt.isAfter(now);
    }

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_programs",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "program_id")
    )
    @Builder.Default
    private Set<Program> programs = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_cohorts",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "cohort_id")
    )
    @Builder.Default
    private Set<Cohort> cohorts = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_cohort_id")
    private Cohort assignedCohort;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_intern_id")
    private User assignedIntern;

    // The user_notifications join table is gone (V11). notifications.recipient_id was always
    // the column actually written and read; this side was never populated.

    @Column(name = "notification_opt_in")
    @Builder.Default
    private boolean notificationOptIn = true;

    @Column(name = "parking_request_opt_in")
    @Builder.Default
    private boolean parkingRequestOptIn = false;

    @Column(name = "needs_parking")
    @Builder.Default
    private boolean needsParking = false;
}
