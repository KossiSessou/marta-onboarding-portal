package com.marta.onboarding.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "video_progress",
       uniqueConstraints = @UniqueConstraint(columnNames = {"case_id", "video_code"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoProgress extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private Case caseEntity;

    @Column(name = "video_code", nullable = false, length = 50)
    private String videoCode;

    @Column(name = "watched_at")
    private Instant watchedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "last_position_seconds")
    @Builder.Default
    private int lastPositionSeconds = 0;
}
