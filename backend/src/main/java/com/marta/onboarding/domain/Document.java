package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.DocumentDirection;
import com.marta.onboarding.domain.enums.DocumentStatus;
import com.marta.onboarding.domain.enums.DocumentType;
import com.marta.onboarding.domain.enums.ScanStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "documents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private Case caseEntity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentType type;

    @Column(nullable = false, length = 255)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private DocumentDirection direction = DocumentDirection.OUTBOUND;

    @Column(name = "storage_key")
    private String storageKey;

    @Column(name = "mime_type", length = 100)
    private String mimeType;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(nullable = false)
    @Builder.Default
    private boolean required = true;

    /**
     * @deprecated superseded by {@link #status}. Kept until DocumentService migrates onto the
     * state machine, then dropped. Do not add new reads.
     */
    @Deprecated
    @Column(nullable = false)
    @Builder.Default
    private boolean received = false;

    /** @deprecated superseded by {@link #status} — see {@link #received}. */
    @Deprecated
    @Column(nullable = false)
    @Builder.Default
    private boolean approved = false;

    @Column(columnDefinition = "text")
    private String notes;

    // ── review cycle (§5.4 / §7) ────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    @Builder.Default
    private DocumentStatus status = DocumentStatus.PENDING_UPLOAD;

    /** Resubmission inserts a new row rather than overwriting the previous upload. */
    @Column(nullable = false)
    @Builder.Default
    private int version = 1;

    /** Exactly one live row per (case, type) — enforced by a partial unique index. */
    @Column(name = "is_current", nullable = false)
    @Builder.Default
    private boolean current = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_user_id")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    /** Mandatory when status is REJECTED or CORRECTION_REQUESTED (DB CHECK enforces it). */
    @Column(name = "review_comment", columnDefinition = "text")
    private String reviewComment;

    // ── file integrity (§7 upload pipeline) ─────────────────────────────────

    /** Content hash, for dedupe and tamper detection. */
    @Column(length = 64)
    private String sha256;

    /** As supplied by the uploader — sanitized before use in Content-Disposition. */
    @Column(name = "original_filename", length = 255)
    private String originalFilename;

    @Enumerated(EnumType.STRING)
    @Column(name = "scan_status", nullable = false, length = 16)
    @Builder.Default
    private ScanStatus scanStatus = ScanStatus.PENDING;
}
