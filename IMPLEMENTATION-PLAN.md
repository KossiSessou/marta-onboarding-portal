# Technology Intern Onboarding Portal — Implementation Plan

**Architecture:** Spring Boot 3.4 Backend + Next.js 15 Frontend
**Database:** PostgreSQL 15+ via Spring Data JPA
**Source Spec:** `technology-intern-onboarding-portal-spec.md`

---

## 1. Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                    CLIENT (Browser)                          │
│              Next.js 15 + React 19 SPA                       │
│         react-hook-form + Zod validation                     │
│         shadcn/ui + Tailwind CSS                             │
└──────────────────────┬──────────────────────────────────────┘
                       │ REST API (JSON)
                       │ Authorization: Bearer JWT
┌──────────────────────▼──────────────────────────────────────┐
│                  API LAYER (Spring Boot 3.4)                 │
│  ┌─────────────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │ Controllers  │  │   Security   │  │    Validators    │   │
│  │  (REST)      │  │  (JWT Auth)  │  │  (Bean Valid.)   │   │
│  └──────┬──────┘  └──────────────┘  └──────────────────┘   │
│         │                                                    │
│  ┌──────▼──────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │  Services   │  │   Policies   │  │   Schedulers     │   │
│  │ (Business)  │  │  (RBAC)      │  │  (Notifications) │   │
│  └──────┬──────┘  └──────────────┘  └──────────────────┘   │
│         │                                                    │
│  ┌──────▼──────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │ Repositories │  │    DTOs      │  │  Auditing        │   │
│  │  (JPA)      │  │  (Records)   │  │  (AOP)           │   │
│  └──────┬──────┘  └──────────────┘  └──────────────────┘   │
└─────────┼───────────────────────────────────────────────────┘
          │
┌─────────▼───────────────────────────────────────────────────┐
│              DATA LAYER (PostgreSQL 15+)                     │
│  Flyway migrations · UUID PKs · Audit tables                 │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Technology Stack

| Layer | Choice | Version | Rationale |
|-------|--------|---------|-----------|
| Backend Framework | Spring Boot | 3.4.x | Latest stable, Jakarta EE 10 |
| Language | Java | 21 LTS | Virtual threads, records, pattern matching |
| Build Tool | Maven | 3.9+ | Industry standard |
| ORM | Spring Data JPA + Hibernate | 6.6 | Schema-first, type-safe repositories |
| Database | PostgreSQL | 15+ | Native UUID, JSONB support |
| Migrations | Flyway | - | Versioned, repeatable schema changes |
| Auth | Spring Security | 6.x | JWT + RBAC, stateless |
| Password Hashing | BCrypt | - | Spring Security default |
| Validation | Jakarta Bean Validation | 3.0+ | Annotation-based, shared with DTOs |
| Email | Spring Mail + Thymeleaf | - | HTML email templates |
| Scheduling | Spring Scheduler | - | `@Scheduled` for cron jobs |
| File Storage | AWS S3 SDK | - | Local disk adapter for dev |
| API Docs | Springdoc OpenAPI | - | Swagger UI auto-generation |
| Testing | JUnit 5 + Testcontainers | - | Integration tests with real PostgreSQL |
| E2E Testing | Playwright | - | Full happy path tests |
| Frontend | Next.js | 15.x | App Router, React 19, SSR |
| UI Library | shadcn/ui + Tailwind CSS | - | Accessible, mobile-first |
| Frontend Forms | react-hook-form + Zod | - | Client-side validation |
| Frontend State | React Query (TanStack) | - | Server state management |

---

## 3. Project Structure

```
/intern-onboarding
├── backend/                              # Spring Boot Application
│   ├── pom.xml
│   ├── Dockerfile
│   ├── src/main/java/com/marta/onboarding/
│   │   ├── OnboardingApplication.java
│   │   │
│   │   ├── config/                       # Configuration
│   │   │   ├── SecurityConfig.java
│   │   │   ├── CorsConfig.java
│   │   │   ├── JwtConfig.java
│   │   │   ├── AuditConfig.java
│   │   │   ├── S3Config.java
│   │   │   └── AsyncConfig.java
│   │   │
│   │   ├── security/                     # Security
│   │   │   ├── JwtTokenProvider.java
│   │   │   ├── JwtAuthenticationFilter.java
│   │   │   ├── CustomUserDetailsService.java
│   │   │   └── SecurityUtils.java
│   │   │
│   │   ├── domain/                       # JPA Entities
│   │   │   ├── base/
│   │   │   │   └── Auditable.java        # @MappedSuperclass
│   │   │   ├── User.java
│   │   │   ├── OnboardingCase.java
│   │   │   ├── TaskTemplate.java
│   │   │   ├── Task.java
│   │   │   ├── DocumentRequirement.java
│   │   │   ├── DocumentSubmission.java
│   │   │   ├── FileObject.java
│   │   │   ├── PersonalInfoForm.java
│   │   │   ├── EmergencyContact.java
│   │   │   ├── BreezeCardApplication.java
│   │   │   ├── Signature.java
│   │   │   ├── OrientationSession.java
│   │   │   ├── OrientationAttendance.java
│   │   │   ├── ParkingReimbursement.java
│   │   │   ├── NotificationTemplate.java
│   │   │   ├── Notification.java
│   │   │   └── AuditLog.java
│   │   │
│   │   ├── enums/                        # JPA Enums
│   │   │   ├── Role.java
│   │   │   ├── UserStatus.java
│   │   │   ├── CasePhase.java
│   │   │   ├── TaskStatus.java
│   │   │   ├── TaskCategory.java
│   │   │   ├── DueAnchor.java
│   │   │   ├── SubmissionStatus.java
│   │   │   ├── SignatureType.java
│   │   │   ├── OrientationStatus.java
│   │   │   ├── NotificationType.java
│   │   │   ├── NotificationChannel.java
│   │   │   ├── NotificationStatus.java
│   │   │   ├── ReimbursementStatus.java
│   │   │   └── ScanStatus.java
│   │   │
│   │   ├── repository/                   # Spring Data Repos
│   │   │   ├── UserRepository.java
│   │   │   ├── OnboardingCaseRepository.java
│   │   │   ├── TaskTemplateRepository.java
│   │   │   ├── TaskRepository.java
│   │   │   ├── DocumentRequirementRepository.java
│   │   │   ├── DocumentSubmissionRepository.java
│   │   │   ├── FileObjectRepository.java
│   │   │   ├── PersonalInfoFormRepository.java
│   │   │   ├── EmergencyContactRepository.java
│   │   │   ├── BreezeCardApplicationRepository.java
│   │   │   ├── SignatureRepository.java
│   │   │   ├── OrientationSessionRepository.java
│   │   │   ├── OrientationAttendanceRepository.java
│   │   │   ├── ParkingReimbursementRepository.java
│   │   │   ├── NotificationTemplateRepository.java
│   │   │   ├── NotificationRepository.java
│   │   │   └── AuditLogRepository.java
│   │   │
│   │   ├── service/                      # Business Logic
│   │   │   ├── AuthService.java
│   │   │   ├── UserService.java
│   │   │   ├── CaseService.java
│   │   │   ├── TaskService.java
│   │   │   ├── DocumentService.java
│   │   │   ├── FormService.java
│   │   │   ├── SignatureService.java
│   │   │   ├── OrientationService.java
│   │   │   ├── ReimbursementService.java
│   │   │   ├── NotificationService.java
│   │   │   ├── ReadinessService.java
│   │   │   ├── FileStorageService.java
│   │   │   ├── DeadlineCalculator.java
│   │   │   └── AuditService.java
│   │   │
│   │   ├── policy/                       # RBAC
│   │   │   └── AuthorizationPolicy.java
│   │   │
│   │   ├── controller/                   # REST Controllers
│   │   │   ├── AuthController.java
│   │   │   ├── UserController.java
│   │   │   ├── CaseController.java
│   │   │   ├── TaskController.java
│   │   │   ├── DocumentController.java
│   │   │   ├── FormController.java
│   │   │   ├── SignatureController.java
│   │   │   ├── OrientationController.java
│   │   │   ├── ReimbursementController.java
│   │   │   ├── FileController.java
│   │   │   ├── DashboardController.java
│   │   │   └── AdminController.java
│   │   │
│   │   ├── dto/                          # Request/Response Records
│   │   │   ├── auth/
│   │   │   │   ├── LoginRequest.java
│   │   │   │   ├── LoginResponse.java
│   │   │   │   ├── ActivateRequest.java
│   │   │   │   └── ForgotPasswordRequest.java
│   │   │   ├── case/
│   │   │   │   ├── CreateCaseRequest.java
│   │   │   │   ├── CaseResponse.java
│   │   │   │   ├── CaseDetailResponse.java
│   │   │   │   └── CaseListResponse.java
│   │   │   ├── task/
│   │   │   │   ├── TaskResponse.java
│   │   │   │   └── UpdateTaskRequest.java
│   │   │   ├── document/
│   │   │   │   ├── DocumentSubmissionResponse.java
│   │   │   │   └── ReviewDocumentRequest.java
│   │   │   ├── form/
│   │   │   │   ├── PersonalInfoRequest.java
│   │   │   │   ├── EmergencyContactRequest.java
│   │   │   │   └── BreezeCardRequest.java
│   │   │   ├── orientation/
│   │   │   │   ├── SessionResponse.java
│   │   │   │   └── AttendanceUpdateRequest.java
│   │   │   ├── reimbursement/
│   │   │   │   ├── ReimbursementResponse.java
│   │   │   │   └── DecisionRequest.java
│   │   │   ├── notification/
│   │   │   │   └── NotificationResponse.java
│   │   │   ├── dashboard/
│   │   │   │   ├── InternDashboard.java
│   │   │   │   ├── HrDashboard.java
│   │   │   │   ├── ServiceDeskDashboard.java
│   │   │   │   ├── PocDashboard.java
│   │   │   │   └── AdminDashboard.java
│   │   │   └── common/
│   │   │       ├── PageResponse.java
│   │   │       └── ApiResponse.java
│   │   │
│   │   ├── exception/                    # Error Handling
│   │   │   ├── GlobalExceptionHandler.java
│   │   │   ├── AppException.java
│   │   │   ├── ResourceNotFoundException.java
│   │   │   ├── ForbiddenException.java
│   │   │   └── ConflictException.java
│   │   │
│   │   ├── validation/                   # Custom Validators
│   │   │   ├── ValidEnum.java
│   │   │   └── EnumValidator.java
│   │   │
│   │   └── scheduler/                    # Scheduled Jobs
│   │       ├── NotificationDispatcher.java
│   │       ├── ReminderGenerator.java
│   │       ├── WeeklyPocDigest.java
│   │       ├── MonthlyParkingReminder.java
│   │       └── PhaseRecomputer.java
│   │
│   └── src/main/resources/
│       ├── application.yml
│       ├── application-dev.yml
│       ├── application-prod.yml
│       ├── db/migration/                 # Flyway SQL
│       │   ├── V1__create_enums.sql
│       │   ├── V2__create_users.sql
│       │   ├── V3__create_cases.sql
│       │   ├── V4__create_task_templates.sql
│       │   ├── V5__create_tasks.sql
│       │   ├── V6__create_document_requirements.sql
│       │   ├── V7__create_document_submissions.sql
│       │   ├── V8__create_file_objects.sql
│       │   ├── V9__create_personal_info_forms.sql
│   │   │   ├── V10__create_emergency_contacts.sql
│       │   ├── V11__create_breeze_card_applications.sql
│       │   ├── V12__create_signatures.sql
│       │   ├── V13__create_orientation_sessions.sql
│       │   ├── V14__create_orientation_attendance.sql
│       │   ├── V15__create_parking_reimbursements.sql
│       │   ├── V16__create_notification_templates.sql
│       │   ├── V17__create_notifications.sql
│       │   └── V18__create_audit_logs.sql
│       └── templates/email/              # Thymeleaf email templates
│           ├── welcome.html
│           ├── activation.html
│           ├── document-reminder.html
│           ├── document-overdue.html
│           ├── document-approved.html
│           ├── document-action-required.html
│           ├── service-desk-assigned.html
│           ├── trc-assigned.html
│           ├── breeze-card-required.html
│           ├── poc-reminder.html
│           ├── parking-reminder.html
│           ├── orientation-scheduled.html
│           └── onboarding-complete.html
│
├── frontend/                             # Next.js Application
│   ├── package.json
│   ├── next.config.ts
│   ├── tailwind.config.ts
│   ├── tsconfig.json
│   ├── src/
│   │   ├── app/
│   │   │   ├── (auth)/
│   │   │   │   ├── login/page.tsx
│   │   │   │   ├── activate/page.tsx
│   │   │   │   └── forgot-password/page.tsx
│   │   │   ├── (app)/
│   │   │   │   ├── layout.tsx
│   │   │   │   ├── dashboard/page.tsx
│   │   │   │   ├── cases/
│   │   │   │   │   ├── page.tsx
│   │   │   │   │   └── [id]/
│   │   │   │   │       └── page.tsx
│   │   │   │   ├── my-onboarding/page.tsx
│   │   │   │   ├── queue/page.tsx
│   │   │   │   ├── my-interns/page.tsx
│   │   │   │   ├── orientation/page.tsx
│   │   │   │   └── admin/
│   │   │   │       ├── users/page.tsx
│   │   │   │       ├── templates/page.tsx
│   │   │   │       └── notifications/page.tsx
│   │   │   ├── api/health/route.ts
│   │   │   └── layout.tsx
│   │   ├── components/
│   │   │   ├── ui/                       # shadcn/ui components
│   │   │   ├── layout/
│   │   │   │   ├── Sidebar.tsx
│   │   │   │   ├── TopBar.tsx
│   │   │   │   └── AppShell.tsx
│   │   │   ├── dashboard/
│   │   │   ├── cases/
│   │   │   ├── tasks/
│   │   │   ├── documents/
│   │   │   ├── forms/
│   │   │   ├── orientation/
│   │   │   └── shared/
│   │   ├── lib/
│   │   │   ├── api.ts                    # API client
│   │   │   ├── auth.ts                   # Auth utilities
│   │   │   ├── constants.ts
│   │   │   └── utils.ts
│   │   ├── hooks/
│   │   │   ├── useAuth.ts
│   │   │   ├── useCases.ts
│   │   │   ├── useTasks.ts
│   │   │   └── ...
│   │   └── types/
│   │       └── index.ts
│   └── public/
│
├── docker-compose.yml
└── README.md
```

---

## 4. Data Model (Spring Data JPA)

### 4.1 Enumerations

All enums are stored as `VARCHAR` in PostgreSQL using `@Enumerated(EnumType.STRING)`.

```java
public enum Role {
    INTERN, HR, SERVICE_DESK, TRC, POC, ADMIN
}

public enum UserStatus {
    INVITED, ACTIVE, DISABLED
}

public enum CasePhase {
    OFFER_ACCEPTED, DOCUMENTS, TECH_PREP, ORIENTATION_SCHEDULED,
    ORIENTATION_COMPLETE, COMPLETE, WITHDRAWN
}

public enum TaskStatus {
    NOT_STARTED, IN_PROGRESS, COMPLETED, BLOCKED, WAIVED
}

public enum TaskCategory {
    OFFER, SCHOOL_DOCS, IT_PROVISIONING, TRC_RESOURCES,
    SUPERVISOR, FORMS, SIGNATURES, ORIENTATION
}

public enum DueAnchor {
    OFFER_ACCEPTED_AT, INTERNSHIP_START, ORIENTATION_DATE
}

public enum SubmissionStatus {
    NOT_SUBMITTED, SUBMITTED, UNDER_REVIEW, APPROVED,
    REJECTED, CORRECTION_REQUESTED
}

public enum SignatureType {
    OFFER_ACKNOWLEDGEMENT, POLICY_ACKNOWLEDGEMENT,
    CONFIDENTIALITY_AGREEMENT, BADGE_AND_EQUIPMENT_RECEIPT
}

public enum OrientationStatus {
    SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
}

public enum NotificationType {
    OFFER_ACCEPTED_WELCOME, ACCOUNT_ACTIVATION,
    DOCUMENT_DEADLINE_REMINDER, DOCUMENT_OVERDUE,
    DOCUMENT_APPROVED, DOCUMENT_ACTION_REQUIRED,
    SERVICE_DESK_TASKS_ASSIGNED, TRC_TASKS_ASSIGNED,
    BREEZE_CARD_APPLICATION_REQUIRED, POC_ONBOARDING_REMINDER,
    PARKING_REIMBURSEMENT_REMINDER, ORIENTATION_SCHEDULED,
    ONBOARDING_COMPLETE
}

public enum NotificationChannel {
    EMAIL, IN_APP
}

public enum NotificationStatus {
    QUEUED, SENDING, SENT, FAILED, CANCELLED
}

public enum ReimbursementStatus {
    SUBMITTED, APPROVED, REJECTED, PAID
}

public enum ScanStatus {
    PENDING, CLEAN, INFECTED, SKIPPED
}
```

### 4.2 Base Entity (Auditable)

```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class Auditable {

    @CreatedDate
    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false, length = 100)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", length = 100)
    private String updatedBy;
}
```

### 4.3 Entity Mapping (Key Entities)

#### User

```java
@Entity
@Table(name = "users")
public class User extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;  // citext in PostgreSQL

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status = UserStatus.INVITED;

    private String passwordHash;

    @Column(unique = true)
    private String activationCode;

    private Instant activationExpiresAt;

    private String phone;

    private String title;

    private Instant lastLoginAt;

    private Instant deletedAt;

    // Indexes: (role, status), (activationCode)
}
```

#### OnboardingCase

```java
@Entity
@Table(name = "onboarding_cases")
public class OnboardingCase extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String caseNumber;  // e.g., INT-2026-0007

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "intern_user_id", nullable = false)
    private User internUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "poc_user_id")
    private User pocUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hr_owner_user_id", nullable = false)
    private User hrOwnerUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CasePhase phase = CasePhase.OFFER_ACCEPTED;

    @Column(nullable = false)
    private String school;

    private String program;

    private LocalDate expectedGraduation;

    @Column(nullable = false)
    private String department;

    private String workLocation;

    @Column(nullable = false)
    private LocalDate internshipStartDate;

    @Column(nullable = false)
    private LocalDate internshipEndDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offer_letter_file_id")
    private FileObject offerLetterFile;

    @Column(nullable = false)
    private Instant offerAcceptedAt;

    @Column(nullable = false)
    private boolean needsParking = false;

    @Column(nullable = false)
    private boolean needsBreezeCard = true;

    private Instant orientationCompletedAt;

    private Instant completedAt;

    private Instant withdrawnAt;

    private String withdrawnReason;

    // BR-02: Unique partial index enforced via repository query + service check
    // UNIQUE(intern_user_id) WHERE phase NOT IN ('COMPLETE', 'WITHDRAWN')
}
```

#### TaskTemplate

```java
@Entity
@Table(name = "task_templates")
public class TaskTemplate extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String code;  // e.g., IT_CREATE_EMAIL

    @Column(nullable = false)
    private String title;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role ownerRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DueAnchor dueAnchor;

    @Column(nullable = false)
    private int dueOffsetDays;

    @Column(nullable = false)
    private boolean isBlocking = false;

    private String appliesWhen;  // needsParking, needsBreezeCard, or null

    @Column(nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean isActive = true;
}
```

#### Task

```java
@Entity
@Table(name = "tasks")
public class Task extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private OnboardingCase case;

    @Column(nullable = false)
    private String templateCode;  // Snapshot

    @Column(nullable = false)
    private String title;  // Snapshot

    private String description;  // Snapshot

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role assigneeRole;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_user_id")
    private User assigneeUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status = TaskStatus.NOT_STARTED;

    @Column(nullable = false)
    private boolean isBlocking;  // Snapshot

    @Column(nullable = false)
    private LocalDate dueDate;  // Computed

    private Instant startedAt;

    private Instant completedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "completed_by_user_id")
    private User completedByUser;

    private String notes;

    private Instant lastReminderSentAt;

    // Indexes: (case_id), (assignee_role, status, due_date)
    // Unique: (case_id, template_code)
}
```

#### DocumentSubmission

```java
@Entity
@Table(name = "document_submissions")
public class DocumentSubmission extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private OnboardingCase case;

    @Column(nullable = false)
    private String requirementCode;

    @Column(nullable = false)
    private int version = 1;

    @Column(nullable = false)
    private boolean isCurrent = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", nullable = false)
    private FileObject file;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubmissionStatus status = SubmissionStatus.SUBMITTED;

    @Column(nullable = false)
    private LocalDate dueDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by_user_id", nullable = false)
    private User submittedByUser;

    @Column(nullable = false)
    private Instant submittedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_user_id")
    private User reviewedByUser;

    private Instant reviewedAt;

    private String reviewComment;

    // Unique partial: (case_id, requirement_code) WHERE is_current = true
}
```

#### Signature

```java
@Entity
@Table(name = "signatures")
public class Signature extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private OnboardingCase case;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SignatureType signatureType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "signed_by_user_id", nullable = false)
    private User signedByUser;

    @Column(nullable = false)
    private String signerName;  // Typed attestation

    @Column(nullable = false)
    private Instant signedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evidence_file_id")
    private FileObject evidenceFile;

    private String ipAddress;

    // Unique: (case_id, signature_type)
}
```

#### AuditLog (Append-Only)

```java
@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(length = 100)
    private String actorUserId;

    @Column(length = 50)
    private String actorRole;

    @Column(nullable = false, length = 100)
    private String entityType;

    @Column(nullable = false)
    private UUID entityId;

    @Column(nullable = false, length = 100)
    private String action;  // e.g., document.approved

    private UUID caseId;

    @JdbcTypeCode(SqlTypes.JSON)
    private JsonNode changes;  // {before, after}

    private String ipAddress;

    private String userAgent;

    @Column(nullable = false)
    private Instant createdAt;

    // No @LastModifiedDate - append-only
}
```

### 4.4 Flyway Migration Strategy

Migrations are versioned SQL files in `src/main/resources/db/migration/`:

```
V1__create_enums.sql
V2__create_users.sql
V3__create_onboarding_cases.sql
V4__create_task_templates.sql
V5__create_tasks.sql
V6__create_document_requirements.sql
V7__create_document_submissions.sql
V8__create_file_objects.sql
V9__create_personal_info_forms.sql
V10__create_emergency_contacts.sql
V11__create_breeze_card_applications.sql
V12__create_signatures.sql
V13__create_orientation_sessions.sql
V14__create_orientation_attendance.sql
V15__create_parking_reimbursements.sql
V16__create_notification_templates.sql
V17__create_notifications.sql
V18__create_audit_logs.sql
V19__seed_data.sql
```

---

## 5. Authentication Architecture

### 5.1 Flow

```
┌─────────┐     ┌─────────────┐     ┌──────────────┐
│  Client  │────▶│   Gateway   │────▶│  Controllers │
└─────────┘     └──────┬──────┘     └──────────────┘
                       │
                 ┌─────▼─────┐
                 │   JWT     │
                 │  Filter   │
                 └─────┬─────┘
                       │
                 ┌─────▼─────┐
                 │  Security │
                 │  Context   │
                 └───────────┘
```

### 5.2 JWT Configuration

```yaml
app:
  jwt:
    secret: ${JWT_SECRET}
    access-token-expiration: 900000   # 15 minutes
    refresh-token-expiration: 604800000  # 7 days
```

### 5.3 Security Config (Spring Security 6)

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable())  // Stateless JWT
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/health").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authenticationProvider(authenticationProvider)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }
}
```

### 5.4 RBAC Enforcement (§3.2)

```java
@Component
public class AuthorizationPolicy {

    public void authorize(User user, String action, Object resource) {
        // Matrix from spec §3.2
        boolean allowed = switch (user.getRole()) {
            case INTERN -> checkInternPermissions(action, resource);
            case HR -> checkHrPermissions(action, resource);
            case SERVICE_DESK -> checkServiceDeskPermissions(action, resource);
            case TRC -> checkTrcPermissions(action, resource);
            case POC -> checkPocPermissions(action, resource);
            case ADMIN -> true;  // Superset of HR
        };

        if (!allowed) {
            throw new ForbiddenException("Access denied");
        }
    }
}
```

### 5.5 Activation Flow

1. HR creates user → `status = INVITED`, `activationCode = random8Char()`
2. System sends `ACCOUNT_ACTIVATION` email with code
3. User calls `POST /api/auth/activate` with `{code, password}`
4. System validates code, hashes password (BCrypt), sets `status = ACTIVE`

---

## 6. API Contract

### 6.1 Authentication

| Method | Path | Purpose |
|--------|------|---------|
| POST | `/api/auth/login` | email + password → JWT tokens |
| POST | `/api/auth/logout` | Invalidate refresh token |
| POST | `/api/auth/activate` | `{code, password}` → activate account |
| POST | `/api/auth/refresh` | Refresh access token |
| POST | `/api/auth/forgot-password` | Send reset email |
| POST | `/api/auth/reset-password` | `{token, password}` → reset |
| GET | `/api/auth/me` | Current user + role |

### 6.2 Cases

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/cases` | List; filters: phase, pocUserId, q, dueSoon; paginated |
| POST | `/api/cases` | Create from accepted offer |
| GET | `/api/cases/{id}` | Full case detail + readiness |
| PATCH | `/api/cases/{id}` | Edit dates/POC/flags |
| POST | `/api/cases/{id}/withdraw` | `{reason}` |
| POST | `/api/cases/{id}/complete` | Enforces BR-06, BR-08 |
| GET | `/api/cases/{id}/readiness` | `{ready, blockers[]}` |
| GET | `/api/cases/{id}/audit` | HR/ADMIN only |

### 6.3 Tasks

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/tasks` | Queue view; filters: assigneeRole, status, caseId, overdue |
| PATCH | `/api/tasks/{id}` | `{status?, notes?, assigneeUserId?}` |
| POST | `/api/tasks/{id}/waive` | HR/ADMIN, `{reason}` |
| POST | `/api/tasks/{id}/shift-due-date` | HR/ADMIN, `{days, reason}` (BR-03) |

### 6.4 Documents

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/cases/{id}/documents` | Requirements + current submissions |
| POST | `/api/cases/{id}/documents` | `{requirementCode, fileId}` → submit/resubmit |
| POST | `/api/documents/{id}/review` | `{decision, comment?}` — HR only |
| GET | `/api/document-requirements` | Active requirement list |

### 6.5 Forms

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/cases/{id}/personal-info` | Get personal info form |
| PUT | `/api/cases/{id}/personal-info` | Submit/update personal info |
| GET | `/api/cases/{id}/emergency-contacts` | Get emergency contacts |
| PUT | `/api/cases/{id}/emergency-contacts` | Submit/update contacts |
| GET | `/api/cases/{id}/breeze-card` | Get Breeze Card application |
| PUT | `/api/cases/{id}/breeze-card` | Submit/update application |
| POST | `/api/cases/{id}/breeze-card/issue` | TRC/HR, `{cardSerialNumber}` |

### 6.6 Signatures

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/cases/{id}/signatures` | List signatures |
| POST | `/api/cases/{id}/signatures` | `{signatureType, signerName, evidenceFileId?}` |

### 6.7 Orientation

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/orientation/sessions` | List sessions |
| POST | `/api/orientation/sessions` | Create session |
| GET | `/api/orientation/sessions/{id}` | Session detail |
| PATCH | `/api/orientation/sessions/{id}` | Update session |
| POST | `/api/orientation/sessions/{id}/attendees` | `{caseId}` |
| PATCH | `/api/orientation/attendance/{id}` | Day-of checkboxes |
| POST | `/api/orientation/attendance/{id}/complete` | BR-11 |

### 6.8 Reimbursements

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/cases/{id}/reimbursements` | List reimbursements |
| POST | `/api/cases/{id}/reimbursements` | Submit reimbursement |
| POST | `/api/reimbursements/{id}/decision` | `{decision, note?}` (BR-13) |

### 6.9 Files

| Method | Path | Purpose |
|--------|------|---------|
| POST | `/api/files` | Upload (multipart, max 10MB) |
| GET | `/api/files/{id}` | Policy-checked download |

### 6.10 Admin

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/admin/users` | List users |
| POST | `/api/admin/users` | Create user |
| PATCH | `/api/admin/users/{id}` | Update user |
| POST | `/api/admin/users/{id}/resend-invite` | Resend activation |
| GET | `/api/admin/task-templates` | List templates |
| POST | `/api/admin/task-templates` | Create template |
| PATCH | `/api/admin/task-templates/{id}` | Update template |
| GET | `/api/admin/document-requirements` | List requirements |
| POST | `/api/admin/document-requirements` | Create requirement |
| PATCH | `/api/admin/document-requirements/{id}` | Update requirement |
| GET | `/api/admin/notification-templates` | List templates |
| PATCH | `/api/admin/notification-templates/{id}` | Update template |
| GET | `/api/admin/notifications` | Delivery log + retry |

### 6.11 Dashboard

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/dashboard` | Role-shaped payload |

---

## 7. Scheduled Jobs

| Job | Schedule | Implementation |
|-----|----------|----------------|
| `dispatchNotifications` | Every 60s | `@Scheduled(fixedRate = 60000)` |
| `generateReminders` | Daily 07:45 | `@Scheduled(cron = "0 45 7 * * *")` |
| `weeklyPocDigest` | Mon 08:00 | `@Scheduled(cron = "0 0 8 * * MON")` |
| `monthlyParkingReminder` | 1st, 08:00 | `@Scheduled(cron = "0 0 8 1 * *")` |
| `recomputePhases` | Hourly | `@Scheduled(cron = "0 0 * * * *")` |

PostgreSQL advisory locks prevent multiple instances from running the same job.

---

## 8. Error Handling

### 8.1 Exception Hierarchy

```java
public class AppException extends RuntimeException {
    private final String code;
    private final int status;
}

public class ResourceNotFoundException extends AppException { /* 404 */ }
public class ForbiddenException extends AppException { /* 403 */ }
public class ConflictException extends AppException { /* 409 */ }
public class ValidationException extends AppException { /* 422 */ }
```

### 8.2 Global Exception Handler

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(404)
            .body(new ApiResponse("NOT_FOUND", ex.getMessage()));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiResponse> handleForbidden(ForbiddenException ex) {
        return ResponseEntity.status(403)
            .body(new ApiResponse("FORBIDDEN", ex.getMessage()));
    }

    // ... other handlers
}
```

### 8.3 Response Format

```json
{
  "error": {
    "code": "FORBIDDEN",
    "message": "You do not have access to this resource",
    "requestId": "uuid",
    "details": {}
  }
}
```

---

## 9. Frontend Architecture (Next.js 15)

### 9.1 Key Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Routing | App Router | Nested layouts, server components |
| State | TanStack Query | Server state caching, mutations |
| Forms | react-hook-form + Zod | Same schemas as backend validation |
| UI | shadcn/ui + Tailwind | Accessible, mobile-first |
| Auth | HttpOnly cookie (JWT) | XSS-safe |

### 9.2 API Client

```typescript
// src/lib/api.ts
const API_BASE = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080/api';

async function apiFetch<T>(path: string, options?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    credentials: 'include', // Include cookies
    headers: {
      'Content-Type': 'application/json',
      ...options?.headers,
    },
  });

  if (!response.ok) {
    throw new ApiError(response.status, await response.json());
  }

  return response.json();
}
```

### 9.3 Role-Based Routing

```typescript
// Middleware protects routes by role
const roleRoutes: Record<string, string[]> = {
  INTERN: ['/my-onboarding'],
  HR: ['/cases', '/orientation'],
  SERVICE_DESK: ['/queue'],
  TRC: ['/queue'],
  POC: ['/my-interns'],
  ADMIN: ['/admin'],
};
```

### 9.4 Key Components

| Component | Purpose |
|-----------|---------|
| `AppShell` | Top bar + sidebar (collapses to bottom tabs on mobile) |
| `Dashboard` | Role-specific dashboard view |
| `CaseDetail` | Tabbed view (Overview, Tasks, Documents, etc.) |
| `TaskQueue` | Flat table with bulk actions |
| `DocumentUpload` | Drag-drop with progress |
| `SignatureCapture` | Typed attestation with audit |
| `OrientationConsole` | Day-of checklist toggles |

---

## 10. Implementation Phases

### Phase 0 — Foundation (Days 1-2)

**Backend:**
- [ ] Initialize Spring Boot 3.4 project with Maven
- [ ] Configure `application.yml` (PostgreSQL, Flyway, JWT)
- [ ] Create all JPA entities with `@GeneratedValue(UUID)`
- [ ] Create `Auditable` base class
- [ ] Create Flyway migrations (V1-V18)
- [ ] Create seed data (V19)
- [ ] Implement `/api/health` endpoint
- [ ] Configure Springdoc OpenAPI

**Frontend:**
- [ ] Initialize Next.js 15 project
- [ ] Configure Tailwind CSS + shadcn/ui
- [ ] Create API client utility
- [ ] Create auth context provider

**Acceptance Criteria:**
- `mvn spring-boot:run` starts successfully
- Flyway migrations run clean
- Seed data loads
- `/api/health` returns 200
- Swagger UI accessible at `/swagger-ui.html`

---

### Phase 1 — Identity and Access (Days 3-5)

**Backend:**
- [ ] Implement `User` entity + repository
- [ ] Implement `JwtTokenProvider` (generate, validate, extract)
- [ ] Implement `JwtAuthenticationFilter`
- [ ] Implement `CustomUserDetailsService`
- [ ] Implement `SecurityConfig` (SecurityFilterChain)
- [ ] Implement `AuthController` (login, activate, refresh, forgot-password)
- [ ] Implement `AuthorizationPolicy` (RBAC matrix from §3.2)
- [ ] Implement rate limiting (5 attempts/15min)
- [ ] Write integration tests for auth flow

**Frontend:**
- [ ] Login page
- [ ] Activate page
- [ ] Forgot password page
- [ ] App shell with role-based navigation
- [ ] Auth hook (useAuth)
- [ ] Protected route middleware

**Acceptance Criteria:**
- One user per role can activate and log in
- JWT tokens issued and validated
- Refresh token rotation works
- Integration test proves each role receives 403 on denied endpoints

---

### Phase 2 — Case and Task Engine (Days 6-9)

**Backend:**
- [ ] Implement `CaseService` (create, update, withdraw, complete)
- [ ] Implement `TaskService` (CRUD, status transitions, waive, shift-due-date)
- [ ] Implement `DeadlineCalculator` (§5.2 logic)
- [ ] Implement `ReadinessService` (compute readiness + blockers)
- [ ] Implement phase state machine (§5.1)
- [ ] Implement `AuditService` (append-only audit log)
- [ ] Implement case number generation (INT-YYYY-NNNN)
- [ ] Write tests for BR-01 through BR-04

**Frontend:**
- [ ] Case list page (HR/Admin)
- [ ] Case detail page with tabs
- [ ] Task queue page (Service Desk/TRC)
- [ ] My Onboarding page (Intern)

**Acceptance Criteria:**
- Creating a case generates full task checklist with correct due dates
- Weekend roll-forward works
- Editing start date recalculates open items only
- BR-01 through BR-04 have named passing tests

---

### Phase 3 — Documents and Forms (Days 10-13)

**Backend:**
- [ ] Implement `FileStorageService` (S3/local adapter)
- [ ] Implement `FileController` (upload, download with policy check)
- [ ] Implement `DocumentService` (submit, resubmit, review)
- [ ] Implement `FormService` (PersonalInfo, EmergencyContact, BreezeCard)
- [ ] Implement file type sniffing (magic bytes)
- [ ] Implement SHA-256 checksum
- [ ] Write tests for BR-05, BR-09

**Frontend:**
- [ ] File upload component with progress
- [ ] Document review page (inline PDF preview)
- [ ] Personal Info form
- [ ] Emergency Contact form
- [ ] Breeze Card application form
- [ ] Breeze Card issuance UI

**Acceptance Criteria:**
- Intern uploads PDF, HR requests correction, intern resubmits as v2, HR approves
- `.exe` renamed to `.pdf` is rejected
- Case advances to `TECH_PREP` when all docs approved
- BR-05 and BR-09 tested

---

### Phase 4 — Notifications (Days 14-16)

**Backend:**
- [ ] Implement `NotificationTemplate` entity + repository
- [ ] Implement `NotificationService` (queue, dedupe, render)
- [ ] Implement email adapter (Thymeleaf templates)
- [ ] Implement `NotificationDispatcher` (scheduled job)
- [ ] Implement `ReminderGenerator` (daily job)
- [ ] Implement retry logic (exponential backoff)
- [ ] Implement admin delivery log

**Frontend:**
- [ ] Notification bell with count
- [ ] Notification list page
- [ ] Admin notification log page

**Acceptance Criteria:**
- Case creation queues types 1, 2, 7, 8, 9, 10
- Running `generateReminders` twice inserts rows exactly once
- Forced provider failure retries then marks `FAILED`
- All 13 notification types functional

---

### Phase 5 — Role Dashboards and Queues (Days 17-20)

**Backend:**
- [ ] Implement `DashboardController` (role-shaped payloads)
- [ ] Implement query optimizations (avoid N+1)
- [ ] Implement cursor-based pagination

**Frontend:**
- [ ] Intern dashboard (progress ring, phase stepper, attention card)
- [ ] HR dashboard (counters, case table, review queue)
- [ ] Service Desk / TRC queue (flat table, bulk actions)
- [ ] POC dashboard (intern cards, parking decisions)
- [ ] Admin dashboard (user/template management)
- [ ] Mobile-responsive layouts (360px minimum)

**Acceptance Criteria:**
- Each role sees only permitted data
- Overdue items sort to the top
- UI usable at 360px width
- Dashboard loads under 2s at p95

---

### Phase 6 — Orientation, Signatures, Reimbursements (Days 21-24)

**Backend:**
- [ ] Implement `OrientationService` (sessions, attendance)
- [ ] Implement day-of console logic (BR-11)
- [ ] Implement `SignatureService` (capture, unique per type)
- [ ] Implement `ReimbursementService` (submit, approve/reject)
- [ ] Implement case completion logic (BR-06, BR-07, BR-08)
- [ ] Write tests for BR-06, BR-07, BR-08, BR-11

**Frontend:**
- [ ] Orientation session management
- [ ] Day-of console (toggle chips, fields)
- [ ] Signature capture cards
- [ ] Parking reimbursement submit/approve
- [ ] Completion flow with blocker list

**Acceptance Criteria:**
- Completion blocked until BR-06, BR-07, BR-08, BR-11 satisfied
- Completion succeeds and sends type 13 notification
- All signatures stored with audit trail

---

### Phase 7 — Hardening (Days 25-28)

**Backend:**
- [ ] Security headers (CSP, HSTS, nosniff)
- [ ] Rate limiting (Bucket4j)
- [ ] Structured JSON logging
- [ ] CORS configuration
- [ ] CSV export endpoint

**Frontend:**
- [ ] Accessibility audit (axe-core)
- [ ] Error boundaries
- [ ] Loading states
- [ ] Empty states

**Testing:**
- [ ] Playwright E2E: Full happy path (§13.1)
- [ ] `npm audit` no high/critical issues
- [ ] axe reports no serious violations

**Documentation:**
- [ ] README with runbook
- [ ] API documentation (Swagger)
- [ ] Deployment guide

**Acceptance Criteria:**
- Playwright E2E covering §13.1 passes
- `npm audit` shows no high or critical issues
- axe reports no serious violations on main screens

---

## 11. End-to-End Happy Path (Playwright)

```
1. HR creates a case → case appears in HR list
2. Intern receives activation email → activates account
3. Intern logs in → sees My Onboarding dashboard
4. Intern uploads 3 documents → status shows SUBMITTED
5. HR approves all 3 → status shows APPROVED
6. Service Desk completes 4 IT tasks → tasks marked COMPLETED
7. TRC completes tech package → marks COMPLETED
8. Intern submits Breeze Card application → TRC issues card
9. Intern submits Personal Info + Emergency Contact → forms locked
10. POC completes workspace prep → task marked COMPLETED
11. HR schedules orientation → intern notified
12. HR runs day-of checklist → all toggles ON
13. HR captures 4 signatures → all signed
14. HR marks onboarding complete → phase = COMPLETE
15. Intern dashboard shows 100% → completion notification exists
```

---

## 12. Docker Configuration

```yaml
# docker-compose.yml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB: onboarding
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data

  backend:
    build: ./backend
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: dev
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/onboarding
      SPRING_DATASOURCE_USERNAME: postgres
      SPRING_DATASOURCE_PASSWORD: postgres
      JWT_SECRET: ${JWT_SECRET}
    depends_on:
      - postgres

  frontend:
    build: ./frontend
    ports:
      - "3000:3000"
    environment:
      NEXT_PUBLIC_API_URL: http://localhost:8080/api

volumes:
  postgres_data:
```

---

## 13. Key Migrations from Original Spec

| Spec (Next.js API) | Revised (Spring Boot) |
|---------------------|----------------------|
| Prisma ORM | Spring Data JPA + Hibernate |
| Auth.js (NextAuth v5) | Spring Security 6 + JWT |
| Next.js API routes | Spring MVC Controllers |
| node-cron worker | Spring Scheduler `@Scheduled` |
| Zod server validation | Jakarta Bean Validation |
| Argon2id hashing | BCrypt (Spring Security default) |
| File adapter (.eml) | Spring Mail + Thymeleaf |
| Prisma migrations | Flyway SQL migrations |

---

## 14. Open Questions and Defaults

| # | Question | Default Used |
|---|----------|--------------|
| Q1 | Four required HR signatures? | Offer Acknowledgement, Policy Acknowledgement, Confidentiality Agreement, Badge & Equipment Receipt |
| Q2 | Who signs? | HR captures each signature, records typed name |
| Q3 | MARTA SSO for v1? | No. Email + password with activation code |
| Q4 | Portal provisions accounts? | Only tracks; humans do provisioning |
| Q5 | University documents? | 5 in spec §14.2; Admin can edit |
| Q6 | Parking reimbursement pays? | No. Records, routes for approval, hands off to finance |
| Q7 | Breeze Card external form? | No. Built in-portal |
| Q8 | Interns without transit needs? | Yes — `needsBreezeCard` flag |
| Q9 | Notification timezone? | All `America/New_York`, reminders at 08:00 |
| Q10 | Cohort onboarding? | Out of scope v1 |

---

## 15. Success Criteria

1. An intern completes every onboarding step without email attachments
2. HR sees phase, document status, and readiness on one screen
3. Service Desk and TRC receive work automatically at case creation
4. POCs receive notices, reminders, and parking prompts automatically
5. Every required document tracked from upload through approval
6. Orientation readiness is live and explains specific blockers
7. All 13 notification types fire automatically and are visible in delivery log
