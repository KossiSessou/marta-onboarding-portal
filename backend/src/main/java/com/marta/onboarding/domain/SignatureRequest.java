package com.marta.onboarding.domain;

import com.marta.onboarding.domain.enums.SignatureType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "signature_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SignatureRequest extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private Case caseEntity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SignatureType signatureType;

    @Column(name = "signer_name", length = 255)
    private String signerName;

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
