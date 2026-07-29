package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.SignatureType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "intern_signatures")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InternSignature extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intern_id", nullable = false)
    private User intern;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SignatureType type;

    @Column(name = "signed")
    @Builder.Default
    private boolean signed = false;

    @Column(name = "signed_at")
    private Instant signedAt;

    @Column(name = "typed_name", length = 255)
    private String typedName;

    @Column(name = "document_url")
    private String documentUrl;
}
