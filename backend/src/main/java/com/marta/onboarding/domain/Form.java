package com.marta.onboarding.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Table(name = "forms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Form extends Auditable {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private Case caseEntity;

    @Column(name = "form_type", nullable = false, length = 50)
    private String formType;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "jsonb")
    private String data;

    @Column(nullable = false)
    @Builder.Default
    private boolean completed = false;
}
