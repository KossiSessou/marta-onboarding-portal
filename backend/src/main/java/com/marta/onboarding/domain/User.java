package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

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

    @Column(name = "activation_token")
    private String activationToken;

    @Column(name = "password_hash")
    private String passwordHash;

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

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_notifications",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "notification_id")
    )
    @Builder.Default
    private Set<Notification> notifications = new HashSet<>();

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
