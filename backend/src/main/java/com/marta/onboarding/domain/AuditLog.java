package com.marta.onboarding.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * One row per state-changing action (BR-11).
 *
 * Deliberately does NOT extend {@link Auditable}: that adds mutable created/updated metadata,
 * and these rows are immutable by construction. Database triggers reject UPDATE and DELETE.
 */
@Entity
@Table(name = "audit_log")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(name = "occurred_at", nullable = false)
    @Builder.Default
    private Instant occurredAt = Instant.now();

    /** Null for scheduled jobs, which act with no principal. */
    @Column(name = "actor_user_id")
    private UUID actorUserId;

    @Column(name = "actor_email", length = 320)
    private String actorEmail;

    @Column(name = "actor_role", length = 20)
    private String actorRole;

    /** e.g. CASE_CREATE, TASK_COMPLETE, DATE_SELECTION_OVERRIDDEN. */
    @Column(nullable = false, length = 64)
    private String action;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    @Column(name = "entity_id")
    private UUID entityId;

    /** Denormalised so a per-case history is one indexed lookup. */
    @Column(name = "case_id")
    private UUID caseId;

    @Column(nullable = false, length = 500)
    private String summary;

    /**
     * Before/after values, reasons — anything worth keeping without a schema change.
     * Hibernate 6 maps this to jsonb natively via SqlTypes.JSON, using the Jackson already on
     * the classpath, so no extra JSON-type dependency is needed.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> details;
}
