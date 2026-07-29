# Technology Intern Onboarding Portal — Build Specification

**Version:** 2.0 (agent-executable rewrite of SRS v1.0)
**Source SRS author:** Sabrina Daniel — Business Analyst / Project Manager
**Organization:** MARTA Technology
**Document purpose:** A single, self-contained specification an AI coding agent can execute end to end.

---

## 0. How to Use This Document

Build in three passes, in this exact order. Do not skip ahead — each pass is the input to the next.

| Pass | Section | Deliverable | Gate before moving on |
|---|---|---|---|
| **1 — Data model** | §4–§6 | Schema file (Prisma/SQL), enums, seed data, migrations | Migrations run clean; seed data loads; ERD matches §4.2 |
| **2 — Architecture** | §7–§10 | Project scaffold, module boundaries, API contract, auth, jobs, email adapters | App boots, `/health` returns 200, auth round-trips, one stub endpoint per module |
| **3 — Code** | §11–§14 | Feature implementation phase by phase | Each phase's acceptance criteria in §13 pass |

Rules for the implementing agent:

1. **Never invent a business rule.** If something is not specified here, use §15 (Open Questions) — implement the stated default and add a `// SPEC-GAP:` comment.
2. **Rule IDs are traceability anchors.** Every business rule `BR-xx` must map to at least one automated test named after it.
3. **Everything is server-authoritative.** No status, permission, or due-date calculation may live only in the browser.
4. **Notifications are data, not side effects.** Write a `Notification` row first; a worker sends it. Never call the email provider inline from a request handler.

---

## 1. Product Overview

### 1.1 Problem

Intern onboarding at MARTA Technology is coordinated by hand over email across five parties. Tasks are missed, deadlines are invisible, and no one can answer "is this intern ready for Orientation Day?" without asking three people.

### 1.2 Solution

A role-based web portal that instantiates a standard onboarding checklist the moment an offer is accepted, computes every deadline from the internship dates, routes work automatically to Service Desk / TRC / POC, tracks document review and signatures, and reports orientation readiness in real time.

### 1.3 Scope of Version 1

**In scope**

- Onboarding case creation from an accepted offer letter
- Task checklist generation, assignment, and status tracking
- Document upload, review, approve/reject/request-correction
- In-portal Personal Information, Emergency Contact, and Breeze Card forms
- Service Desk and TRC work queues
- POC monitoring and parking reimbursement tracking
- HR signature capture (4 signatures)
- Orientation session scheduling and day-of checklist
- Automated, templated email notifications with a scheduled reminder engine
- Role-scoped dashboards
- Audit log

**Out of scope for v1** (design for it, do not build it)

- Real MARTA SSO / SAML integration — see §9.1 for the required seam
- Actual provisioning of email accounts, Microsoft accounts, or laptops (the portal *tracks* this human work, it does not perform it)
- Payment/disbursement of parking reimbursements (portal records and approves; finance pays outside the system)
- E-signature legal certification (DocuSign-class); v1 uses typed-name attestation with audit trail
- SMS/push notifications (channel enum exists, only `EMAIL` implemented)
- Multi-tenant / non-Technology departments
- Reporting exports beyond CSV

### 1.4 Assumptions

- Cohort size is small: tens of interns per term, under ~500 total users. Optimize for correctness and clarity, not scale.
- One intern has exactly one active onboarding case per internship term; a returning intern gets a new case.
- HR is the only role that can create cases and mark onboarding complete.
- All users have a valid email address before they touch the system.

---

## 2. Glossary

| Term | Definition |
|---|---|
| **Case** | `OnboardingCase` — the aggregate root for one intern's one internship term. Everything hangs off it. |
| **POC** | Point of Contact — the intern's assigned supervisor. |
| **TRC** | Technology Resource Center — prepares Breeze Cards and technology packages. |
| **Breeze Card** | MARTA transit fare card issued to interns. |
| **Task template** | Reusable definition of a checklist item, including who owns it and how its due date is computed. |
| **Task** | A concrete instance of a template attached to one case. |
| **Anchor** | The date a due date is calculated from (offer acceptance, start date, or orientation date). |
| **Blocking task** | A task that must be `COMPLETED` or `WAIVED` before orientation may be completed. |
| **Readiness** | Derived boolean: all blocking tasks done, all required docs approved, all 4 signatures captured. |

---

## 3. Roles and Permissions

### 3.1 Roles

| Role | Enum value | Description |
|---|---|---|
| Intern | `INTERN` | Completes tasks, uploads documents, fills forms, views own progress |
| HR | `HR` | Creates cases, reviews documents, schedules orientation, captures signatures, closes onboarding |
| Service Desk | `SERVICE_DESK` | Works the account/laptop/software queue |
| TRC | `TRC` | Works the Breeze Card / technology package queue |
| POC / Supervisor | `POC` | Monitors assigned interns, prepares workspace, approves parking reimbursements |
| Admin | `ADMIN` | Manages users, task templates, document requirements, notification templates. Superset of HR. |

### 3.2 Permission Matrix

`O` = own case only · `A` = assigned records only · `✓` = all records · `—` = no access

| Capability | INTERN | HR | SERVICE_DESK | TRC | POC | ADMIN |
|---|:--:|:--:|:--:|:--:|:--:|:--:|
| View own dashboard | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| View case detail | O | ✓ | A | A | A | ✓ |
| Create onboarding case | — | ✓ | — | — | — | ✓ |
| Edit internship dates / POC | — | ✓ | — | — | — | ✓ |
| Upload school documents | O | ✓ | — | — | — | ✓ |
| Review / approve documents | — | ✓ | — | — | — | ✓ |
| Submit Personal Info / Emergency Contact | O | — | — | — | — | ✓ |
| Submit Breeze Card application | O | — | — | — | — | ✓ |
| View Breeze Card application data | O | ✓ | — | ✓ | — | ✓ |
| Update Service Desk tasks | — | ✓ | A | — | — | ✓ |
| Update TRC tasks | — | ✓ | — | A | — | ✓ |
| Update POC tasks | — | ✓ | — | — | A | ✓ |
| Capture HR signature | — | ✓ | — | — | — | ✓ |
| Schedule orientation | — | ✓ | — | — | — | ✓ |
| Record day-of orientation steps | — | ✓ | — | — | — | ✓ |
| Submit parking reimbursement | O | — | — | — | — | ✓ |
| Approve parking reimbursement | — | ✓ | — | — | A | ✓ |
| Mark onboarding complete | — | ✓ | — | — | — | ✓ |
| Manage users & templates | — | — | — | — | — | ✓ |
| View audit log | — | ✓ | — | — | — | ✓ |

**Enforcement rule:** permissions are checked in a single server-side `authorize(user, action, resource)` policy module. Route handlers call it; UI only hides what the policy would deny.

---

# PASS 1 — DATA MODEL

## 4. Data Model

Target: PostgreSQL 15+ via Prisma. All tables use `id UUID` primary keys (`gen_random_uuid()`), plus `createdAt` and `updatedAt` timestamptz. Soft delete via nullable `deletedAt` on `User`, `TaskTemplate`, `DocumentRequirement`, and `OrientationSession` only.

### 4.1 Enumerations

```
Role                = INTERN | HR | SERVICE_DESK | TRC | POC | ADMIN
UserStatus          = INVITED | ACTIVE | DISABLED
CasePhase           = OFFER_ACCEPTED | DOCUMENTS | TECH_PREP | ORIENTATION_SCHEDULED
                    | ORIENTATION_COMPLETE | COMPLETE | WITHDRAWN
TaskStatus          = NOT_STARTED | IN_PROGRESS | COMPLETED | BLOCKED | WAIVED
TaskCategory        = OFFER | SCHOOL_DOCS | IT_PROVISIONING | TRC_RESOURCES
                    | SUPERVISOR | FORMS | SIGNATURES | ORIENTATION
DueAnchor           = OFFER_ACCEPTED_AT | INTERNSHIP_START | ORIENTATION_DATE
SubmissionStatus    = NOT_SUBMITTED | SUBMITTED | UNDER_REVIEW | APPROVED
                    | REJECTED | CORRECTION_REQUESTED
SignatureType       = OFFER_ACKNOWLEDGEMENT | POLICY_ACKNOWLEDGEMENT
                    | CONFIDENTIALITY_AGREEMENT | BADGE_AND_EQUIPMENT_RECEIPT
OrientationStatus   = SCHEDULED | IN_PROGRESS | COMPLETED | CANCELLED
NotificationType    = (see §6.1 catalog — 12 values)
NotificationChannel = EMAIL | IN_APP
NotificationStatus  = QUEUED | SENDING | SENT | FAILED | CANCELLED
ReimbursementStatus = SUBMITTED | APPROVED | REJECTED | PAID
ScanStatus          = PENDING | CLEAN | INFECTED | SKIPPED
```

> `SignatureType` values are the placeholder "four required HR signatures." They are stored as configurable rows, not hard-coded, so they can be renamed without a migration. See §15 Q1.

### 4.2 Entity Relationship Diagram

```mermaid
erDiagram
    User ||--o| OnboardingCase : "is intern of"
    User ||--o{ OnboardingCase : "is POC for"
    User ||--o{ OnboardingCase : "is HR owner of"
    OnboardingCase ||--o{ Task : has
    OnboardingCase ||--o{ DocumentSubmission : has
    OnboardingCase ||--o| PersonalInfoForm : has
    OnboardingCase ||--o{ EmergencyContact : has
    OnboardingCase ||--o| BreezeCardApplication : has
    OnboardingCase ||--o{ Signature : has
    OnboardingCase ||--o{ ParkingReimbursement : has
    OnboardingCase ||--o| OrientationAttendance : has
    OnboardingCase ||--o{ Notification : generates
    OrientationSession ||--o{ OrientationAttendance : hosts
    TaskTemplate ||--o{ Task : instantiates
    DocumentRequirement ||--o{ DocumentSubmission : instantiates
    FileObject ||--o{ DocumentSubmission : "stored as"
    FileObject ||--o{ ParkingReimbursement : "receipt"
    User ||--o{ AuditLog : performs
    NotificationTemplate ||--o{ Notification : renders
```

### 4.3 Tables

#### User

| Field | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| email | citext | unique, not null | login identity |
| firstName | text | not null | |
| lastName | text | not null | |
| role | Role | not null | one role per user in v1 |
| status | UserStatus | not null, default `INVITED` | |
| passwordHash | text | nullable | null until activation |
| activationCode | text | nullable, unique | 8-char, single-use |
| activationExpiresAt | timestamptz | nullable | default now + 14 days |
| phone | text | nullable | |
| title | text | nullable | for POC/HR display |
| lastLoginAt | timestamptz | nullable | |
| deletedAt | timestamptz | nullable | |

Indexes: `(role, status)`, `(activationCode)`.

#### OnboardingCase

| Field | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| caseNumber | text | unique, not null | human-readable, e.g. `INT-2026-0007` |
| internUserId | uuid | FK → User, not null | |
| pocUserId | uuid | FK → User, nullable | must have role `POC` |
| hrOwnerUserId | uuid | FK → User, not null | must have role `HR` or `ADMIN` |
| phase | CasePhase | not null, default `OFFER_ACCEPTED` | see §5.1 |
| school | text | not null | |
| program | text | nullable | major / degree program |
| expectedGraduation | date | nullable | |
| department | text | not null | e.g. "Technology – Infrastructure" |
| workLocation | text | nullable | |
| internshipStartDate | date | not null | |
| internshipEndDate | date | not null | must be > start |
| offerLetterFileId | uuid | FK → FileObject, nullable | |
| offerAcceptedAt | timestamptz | not null | anchor for deadline math |
| needsParking | boolean | not null, default false | |
| needsBreezeCard | boolean | not null, default true | |
| orientationCompletedAt | timestamptz | nullable | |
| completedAt | timestamptz | nullable | set when phase → `COMPLETE` |
| withdrawnAt | timestamptz | nullable | |
| withdrawnReason | text | nullable | |

Constraints: unique partial index on `(internUserId)` where `phase NOT IN ('COMPLETE','WITHDRAWN')` — one active case per intern (**BR-02**).

#### TaskTemplate

| Field | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| code | text | unique, not null | stable key, e.g. `IT_CREATE_EMAIL` |
| title | text | not null | |
| description | text | nullable | |
| ownerRole | Role | not null | who is responsible |
| category | TaskCategory | not null | |
| dueAnchor | DueAnchor | not null | |
| dueOffsetDays | integer | not null | negative = before anchor |
| isBlocking | boolean | not null, default false | blocks orientation completion |
| appliesWhen | text | nullable | condition key: `needsParking`, `needsBreezeCard`, or null = always |
| sortOrder | integer | not null | |
| isActive | boolean | not null, default true | |

#### Task

| Field | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| caseId | uuid | FK → OnboardingCase, not null, cascade delete | |
| templateCode | text | not null | snapshot of template code |
| title | text | not null | snapshot — template edits don't rewrite history |
| description | text | nullable | snapshot |
| category | TaskCategory | not null | |
| assigneeRole | Role | not null | |
| assigneeUserId | uuid | FK → User, nullable | specific person if known |
| status | TaskStatus | not null, default `NOT_STARTED` | |
| isBlocking | boolean | not null | snapshot |
| dueDate | date | not null | computed, see §5.2 |
| startedAt | timestamptz | nullable | |
| completedAt | timestamptz | nullable | |
| completedByUserId | uuid | FK → User, nullable | |
| notes | text | nullable | |
| lastReminderSentAt | timestamptz | nullable | reminder de-dup |

Indexes: `(caseId)`, `(assigneeRole, status, dueDate)`, unique `(caseId, templateCode)`.

#### DocumentRequirement

| Field | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| code | text | unique, not null | e.g. `SCHOOL_ENROLLMENT_VERIFICATION` |
| name | text | not null | |
| description | text | nullable | instructions shown to intern |
| isRequired | boolean | not null, default true | |
| allowedMimeTypes | text[] | not null | default PDF + DOC + DOCX |
| maxSizeBytes | integer | not null, default 10485760 | 10 MB |
| dueAnchor | DueAnchor | not null | |
| dueOffsetDays | integer | not null | |
| sortOrder | integer | not null | |
| isActive | boolean | not null, default true | |

#### DocumentSubmission

| Field | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| caseId | uuid | FK → OnboardingCase, not null | |
| requirementCode | text | not null | |
| version | integer | not null, default 1 | increments on resubmit |
| isCurrent | boolean | not null, default true | one current per (case, requirement) |
| fileId | uuid | FK → FileObject, not null | |
| status | SubmissionStatus | not null, default `SUBMITTED` | |
| dueDate | date | not null | computed |
| submittedByUserId | uuid | FK → User, not null | |
| submittedAt | timestamptz | not null | |
| reviewedByUserId | uuid | FK → User, nullable | |
| reviewedAt | timestamptz | nullable | |
| reviewComment | text | nullable | required when status is `REJECTED` or `CORRECTION_REQUESTED` |

Unique partial index on `(caseId, requirementCode)` where `isCurrent = true`.

#### FileObject

| Field | Type | Constraints | Notes |
|---|---|---|---|
| id | uuid | PK | |
| storageKey | text | unique, not null | path/key in object store |
| originalName | text | not null | sanitized |
| mimeType | text | not null | validated by magic bytes, not extension |
| sizeBytes | integer | not null | |
| checksumSha256 | text | not null | |
| scanStatus | ScanStatus | not null, default `PENDING` | |
| uploadedByUserId | uuid | FK → User, not null | |

#### PersonalInfoForm

One per case. Fields: `caseId` (unique FK), `legalFirstName`, `legalMiddleName?`, `legalLastName`, `preferredName?`, `dateOfBirth` (date), `addressLine1`, `addressLine2?`, `city`, `state`, `postalCode`, `personalEmail`, `mobilePhone`, `tshirtSize?`, `dietaryRestrictions?`, `submittedAt`, `submittedByUserId`, `lockedAt?` (set when HR approves; blocks further edits).

> **Do not store SSN, driver's license, or bank details.** Those stay in the HRIS. See §12.3.

#### EmergencyContact

One-to-many (1–2 rows per case). Fields: `caseId`, `contactOrder` (1 or 2), `fullName`, `relationship`, `primaryPhone`, `alternatePhone?`, `email?`, `addressLine1?`, `city?`, `state?`, `postalCode?`, `submittedAt`, `submittedByUserId`.

Unique `(caseId, contactOrder)`. At least one row required for readiness.

#### BreezeCardApplication

One per case. Fields: `caseId` (unique FK), `applicantFullName`, `homeAddressLine1`, `city`, `state`, `postalCode`, `phone`, `photoFileId?` (FK → FileObject), `commuteMethod` (text), `submittedAt`, `status` (`SubmissionStatus`), `issuedAt?`, `cardSerialNumber?`, `issuedByUserId?`.

**BR-09**: `issuedAt` may not be set unless `submittedAt` is non-null.

#### Signature

| Field | Type | Constraints |
|---|---|---|
| id | uuid | PK |
| caseId | uuid | FK → OnboardingCase, not null |
| signatureType | SignatureType | not null |
| signedByUserId | uuid | FK → User, not null (the HR user capturing it) |
| signerName | text | not null (typed attestation name) |
| signedAt | timestamptz | not null |
| evidenceFileId | uuid | FK → FileObject, nullable (scanned wet signature) |
| ipAddress | text | nullable |

Unique `(caseId, signatureType)`. **BR-10**: all four types must exist before `phase → COMPLETE`.

#### OrientationSession

Fields: `id`, `title`, `sessionDate` (date), `startTime`, `endTime`, `location`, `capacity` (int), `facilitatorUserId` (FK → User), `status` (`OrientationStatus`), `notes?`, `deletedAt?`.

#### OrientationAttendance

Fields: `id`, `sessionId` (FK), `caseId` (FK, unique), `registeredAt`, `checkedInAt?`, `photoTakenAt?`, `badgePrintedAt?`, `badgeNumber?`, `laptopIssuedAt?`, `laptopAssetTag?`, `credentialsIssuedAt?`, `completedAt?`, `noShow` (bool, default false).

**BR-11**: `completedAt` may only be set when `photoTakenAt`, `badgePrintedAt`, `laptopIssuedAt`, and `credentialsIssuedAt` are all non-null.

#### ParkingReimbursement

Fields: `id`, `caseId` (FK), `periodStart` (date), `periodEnd` (date), `amountCents` (int, > 0), `receiptFileId` (FK → FileObject, not null), `description?`, `status` (`ReimbursementStatus`, default `SUBMITTED`), `submittedByUserId`, `submittedAt`, `decidedByUserId?`, `decidedAt?`, `decisionNote?`.

#### NotificationTemplate

Fields: `id`, `type` (`NotificationType`, unique), `channel`, `subjectTemplate` (text, Handlebars-style `{{var}}`), `bodyTemplate` (text), `isActive`.

#### Notification

| Field | Type | Notes |
|---|---|---|
| id | uuid | PK |
| caseId | uuid | FK, nullable |
| type | NotificationType | not null |
| channel | NotificationChannel | not null |
| recipientUserId | uuid | FK → User, not null |
| recipientEmail | text | snapshot at queue time |
| subject | text | rendered |
| body | text | rendered |
| status | NotificationStatus | default `QUEUED` |
| scheduledFor | timestamptz | not null; now() for immediate |
| sentAt | timestamptz | nullable |
| attemptCount | integer | default 0 |
| lastError | text | nullable |
| dedupeKey | text | unique, not null — see §6.3 |
| readAt | timestamptz | nullable (in-app) |

Index: `(status, scheduledFor)` for the worker poll.

#### AuditLog

Fields: `id`, `actorUserId?`, `actorRole?`, `entityType`, `entityId`, `action` (text, e.g. `document.approved`), `caseId?`, `changes` (jsonb: `{before, after}`), `ipAddress?`, `userAgent?`, `createdAt`. Append-only — no update or delete grants.

---

## 5. Business Rules and State Machines

### 5.1 Case Phase Machine

```mermaid
stateDiagram-v2
    [*] --> OFFER_ACCEPTED : HR creates case from accepted offer
    OFFER_ACCEPTED --> DOCUMENTS : tasks generated + welcome sent
    DOCUMENTS --> TECH_PREP : all required documents APPROVED
    TECH_PREP --> ORIENTATION_SCHEDULED : intern assigned to a session
    ORIENTATION_SCHEDULED --> ORIENTATION_COMPLETE : day-of checklist done
    ORIENTATION_COMPLETE --> COMPLETE : 4 signatures + all blocking tasks done
    OFFER_ACCEPTED --> WITHDRAWN
    DOCUMENTS --> WITHDRAWN
    TECH_PREP --> WITHDRAWN
    ORIENTATION_SCHEDULED --> WITHDRAWN
```

Phase advances automatically when its condition is met (evaluated after every mutation on the case). `WITHDRAWN` is HR-only and manual; it cancels all `QUEUED` notifications for the case.

### 5.2 Deadline Calculation

```
dueDate = anchorDate(case, template.dueAnchor) + template.dueOffsetDays  (calendar days)
if dueDate falls on Sat/Sun -> roll forward to next Monday
if dueDate < today at generation time -> clamp to today + 2 days
```

`anchorDate` resolves: `OFFER_ACCEPTED_AT` → `case.offerAcceptedAt::date`; `INTERNSHIP_START` → `case.internshipStartDate`; `ORIENTATION_DATE` → session date, or `internshipStartDate` if not yet scheduled.

**Recalculation:** if HR edits `internshipStartDate` or reschedules orientation, recompute `dueDate` for all non-`COMPLETED` tasks and non-`APPROVED` document submissions on that case, and re-queue pending reminders.

### 5.3 Task Status Machine

`NOT_STARTED → IN_PROGRESS → COMPLETED`, with `BLOCKED` reachable from either open state and back, and `WAIVED` settable only by HR/ADMIN with a required note. `COMPLETED` and `WAIVED` are terminal unless HR reopens (audited).

### 5.4 Document Review Machine

```
NOT_SUBMITTED → SUBMITTED → UNDER_REVIEW → APPROVED (terminal)
                                        → REJECTED (terminal for that version)
                                        → CORRECTION_REQUESTED → (new version) SUBMITTED
```

Resubmission creates a new row with `version + 1`, sets the prior row `isCurrent = false`. Review comment is mandatory for `REJECTED` and `CORRECTION_REQUESTED`.

### 5.5 Business Rules (Traceable)

| ID | Rule | Enforced where |
|---|---|---|
| **BR-01** | Onboarding begins only after the offer letter is recorded as accepted. Case creation requires `offerAcceptedAt`. | Case create service |
| **BR-02** | An intern may have only one non-terminal case at a time. | DB partial unique index + service check |
| **BR-03** | All deadlines are derived from internship dates via §5.2; users cannot type an arbitrary due date. HR may shift a single task by ± up to 14 days with an audited reason. | Task service |
| **BR-04** | Service Desk and TRC tasks are created and notified immediately on case creation — not gated on document approval. | Case create service |
| **BR-05** | An intern cannot be issued a Breeze Card until the Breeze Card application is submitted. | BreezeCard service (BR-09 constraint) |
| **BR-06** | All four `SignatureType` records must exist before a case can reach `COMPLETE`. | Case completion service |
| **BR-07** | Orientation attendance cannot be marked complete until every `isBlocking` task is `COMPLETED` or `WAIVED` **and** every required document is `APPROVED` **and** Personal Info + at least one Emergency Contact are submitted. | Readiness service |
| **BR-08** | A case cannot reach `COMPLETE` before `orientationCompletedAt` is set. | Case completion service |
| **BR-09** | `BreezeCardApplication.issuedAt` requires `submittedAt`. | DB check constraint + service |
| **BR-10** | Signatures are unique per type per case; re-signing overwrites only with an audit entry. | Unique index + service |
| **BR-11** | Orientation day-of completion requires photo, badge, laptop, and credentials all recorded. | Attendance service |
| **BR-12** | Parking tasks and reimbursement UI appear only when `case.needsParking = true`. | Task generation `appliesWhen` + policy |
| **BR-13** | Only the assigned POC or HR may approve a parking reimbursement, and never the submitter. | Reimbursement policy |
| **BR-14** | Withdrawing a case cancels all `QUEUED` notifications and freezes tasks (read-only). | Withdraw service |
| **BR-15** | Every state-changing action writes exactly one `AuditLog` row. | Service-layer middleware |

---

## 6. Notification Specification

### 6.1 Catalog

| # | `NotificationType` | Trigger | Recipient(s) | Timing |
|---|---|---|---|---|
| 1 | `OFFER_ACCEPTED_WELCOME` | Case created | Intern | Immediate |
| 2 | `ACCOUNT_ACTIVATION` | Intern user invited | Intern | Immediate (separate email, contains activation code + portal link) |
| 3 | `DOCUMENT_DEADLINE_REMINDER` | Document due in 7 days, then 3, then 1 | Intern | 08:00 local on each day |
| 4 | `DOCUMENT_OVERDUE` | Document past due, still not approved | Intern (cc HR owner) | 08:00 local daily, max 5 sends |
| 5 | `DOCUMENT_APPROVED` | Submission → `APPROVED` | Intern | Immediate |
| 6 | `DOCUMENT_ACTION_REQUIRED` | Submission → `REJECTED` or `CORRECTION_REQUESTED` | Intern | Immediate |
| 7 | `SERVICE_DESK_TASKS_ASSIGNED` | Case created | All `SERVICE_DESK` users | Immediate, one digest email listing all tasks |
| 8 | `TRC_TASKS_ASSIGNED` | Case created | All `TRC` users | Immediate, one digest email |
| 9 | `BREEZE_CARD_APPLICATION_REQUIRED` | Case created with `needsBreezeCard` | Intern | Immediate |
| 10 | `POC_ONBOARDING_REMINDER` | Case created; then weekly until orientation | Assigned POC | Immediate, then Mondays 08:00 |
| 11 | `PARKING_REIMBURSEMENT_REMINDER` | `needsParking`; monthly on the 1st during internship | Assigned POC (cc intern) | 08:00 |
| 12 | `ORIENTATION_SCHEDULED` | Attendance created/rescheduled | Intern (cc POC) | Immediate |
| 13 | `ONBOARDING_COMPLETE` | Case → `COMPLETE` | Intern, POC, HR owner | Immediate |

> Types 1 and 2 are separate rows even though both fire at case creation — the SRS lists a congratulations email, an activation email, and a portal login link; the login link lives inside the activation email.

### 6.2 Template Variables

Every template receives: `intern.firstName`, `intern.lastName`, `case.caseNumber`, `case.department`, `case.internshipStartDate`, `poc.fullName`, `hr.fullName`, `portalUrl`, `actionUrl`, plus type-specific `task`, `document`, `session`, and `activationCode`.

Render with a logic-less template engine. HTML email + auto-generated plain-text alternative. All links are absolute and include the deep-link path only — never an auth token in a query string except the activation link, which is single-use and expiring.

### 6.3 De-duplication

`dedupeKey = "{type}:{caseId}:{entityId ?? '-'}:{yyyy-mm-dd of scheduledFor}"`

Insert with `ON CONFLICT (dedupeKey) DO NOTHING`. This makes the scheduler idempotent and safe to run repeatedly.

### 6.4 Delivery

- A worker polls `status = QUEUED AND scheduledFor <= now()` every 60 seconds, batch of 50, `SELECT ... FOR UPDATE SKIP LOCKED`.
- Retries with exponential backoff (1m, 5m, 30m, 2h, 6h); after 5 attempts → `FAILED` and surfaced on the Admin dashboard.
- In non-production, the email adapter writes to `.mail/` as `.eml` files and logs; it never contacts a real provider.

---

# PASS 2 — ARCHITECTURE

## 7. Technology Stack

Fixed choices. Do not substitute without recording the change in §15.

| Layer | Choice | Rationale |
|---|---|---|
| Framework | **Next.js 15+ (App Router), TypeScript strict** | One deployable, SSR for role-scoped dashboards, colocated API routes |
| UI | React 19, **Tailwind CSS**, **shadcn/ui**, lucide-react icons | Fast, accessible primitives, mobile-first |
| Forms/validation | **react-hook-form + Zod**; the same Zod schemas validate on the server | Single source of truth for validation |
| Database | **PostgreSQL 15+** | |
| ORM | **Prisma** | Schema-first fits Pass 1 |
| Auth | **Auth.js (NextAuth v5)**, Credentials provider + activation-code flow, JWT session cookie (httpOnly, secure, sameSite=lax), 8-hour expiry | SSO-swappable |
| File storage | **S3-compatible** via an `IStorageAdapter`; local-disk adapter for dev | |
| Email | **Nodemailer SMTP** behind an `IEmailAdapter`; file adapter for dev | |
| Jobs | **node-cron** in a separate worker process (`worker.ts`), sharing the Prisma client | Adequate at this scale; swap for a queue later |
| Testing | **Vitest** (unit/integration) + **Playwright** (E2E) | |
| Tooling | ESLint, Prettier, `tsc --noEmit` in CI | |

## 8. Application Structure

```
/prisma
  schema.prisma
  /migrations
  seed.ts                     # roles, task templates, doc requirements, notif templates, demo data
/src
  /app
    /(auth)/login  /activate  /forgot-password
    /(app)
      /dashboard                # role-routed shell
      /cases                    # HR/ADMIN list
      /cases/[id]               # case detail (tabs: overview, tasks, documents, forms, signatures, orientation)
      /my-onboarding            # intern view of own case
      /queue                    # SERVICE_DESK + TRC work queue
      /my-interns               # POC view
      /orientation              # sessions + day-of console
      /admin                    # users, templates, notification log
    /api/...                    # route handlers (§10)
  /server
    /db            prisma client singleton
    /auth          session, password hashing (argon2id), activation codes
    /policy        authorize(user, action, resource) — the ONLY permission source
    /services      case, task, document, form, signature, orientation, reimbursement,
                   notification, readiness, audit
    /notifications templates, renderer, dedupe, dispatcher
    /storage       IStorageAdapter (s3 | local)
    /email         IEmailAdapter (smtp | file)
    /validation    Zod schemas shared with client
  /components      ui/, tasks/, documents/, forms/, layout/
  /lib             dates (deadline math), format, constants
/worker
  index.ts         cron registrations
  jobs/            generateReminders, dispatchNotifications, escalateOverdue, recomputePhases
/tests
  unit/ integration/ e2e/
```

**Layering rule (enforced by lint):** `app/` may import from `server/services` and `components`, never from `server/db` directly. Only `server/services` touch Prisma. Services never import from `app/`.

### 8.1 Service Contract Pattern

Every service method takes `(ctx: {user, requestId, ip}, input)` and:

1. Validates input with a Zod schema.
2. Calls `authorize(ctx.user, action, resource)` — throws `ForbiddenError` on deny.
3. Executes inside a transaction.
4. Writes an `AuditLog` row (**BR-15**).
5. Enqueues `Notification` rows (never sends inline).
6. Calls `readinessService.recompute(caseId)` if the mutation could affect phase.
7. Returns a typed DTO with no sensitive fields.

## 9. Cross-Cutting Architecture

### 9.1 Authentication and the SSO Seam

v1 flow:

1. HR creates an intern → user row with `status = INVITED` and a random 8-character `activationCode` (Crockford base32, ambiguous chars removed), expiring in 14 days.
2. Intern receives `ACCOUNT_ACTIVATION` email → `/activate?code=XXXXXXXX` → sets a password → `status = ACTIVE`, code cleared.
3. Subsequent logins: email + password. Argon2id hashing. Rate limit: 5 failed attempts per email per 15 minutes, then a 15-minute lockout.

**SSO seam:** all identity resolution goes through `server/auth/identity.ts` exporting `resolveUser(credentials): Promise<User|null>`. Swapping to MARTA SAML/OIDC replaces that one module plus the Auth.js provider array — no service or route changes.

### 9.2 File Upload Pipeline

Client → `POST /api/files` (multipart, max 10 MB) → server validates size, sniffs magic bytes against `allowedMimeTypes` (reject on mismatch even if the extension looks fine), strips path characters from the filename, computes SHA-256, writes to storage under `cases/{caseId}/{uuid}{ext}`, creates the `FileObject` with `scanStatus = PENDING`.

Downloads are **never** direct storage URLs. `GET /api/files/:id` checks policy, then streams or issues a 5-minute pre-signed URL. Content-Disposition is always `attachment`.

### 9.3 Scheduled Jobs

| Job | Schedule | Work |
|---|---|---|
| `dispatchNotifications` | every 60s | Send `QUEUED` rows due now |
| `generateReminders` | daily 07:45 | Insert reminder/overdue rows for the day (idempotent via dedupeKey) |
| `weeklyPocDigest` | Mon 08:00 | Type 10 for POCs with active interns |
| `monthlyParkingReminder` | 1st, 08:00 | Type 11 where `needsParking` and internship active |
| `recomputePhases` | hourly | Safety net for phase advancement |

All jobs are guarded by a Postgres advisory lock so multiple worker instances are safe.

### 9.4 Error Handling

Typed errors (`ValidationError` 422, `UnauthorizedError` 401, `ForbiddenError` 403, `NotFoundError` 404, `ConflictError` 409, `AppError` 500) map through one API error formatter:

```json
{ "error": { "code": "FORBIDDEN", "message": "...", "requestId": "...", "details": {} } }
```

Never leak stack traces or Prisma messages to the client. Every response carries `X-Request-Id`.

## 10. API Contract

All routes under `/api`, JSON, cookie-authenticated, CSRF-protected on mutations. `:id` is a UUID.

### Auth
| Method | Path | Purpose |
|---|---|---|
| POST | `/auth/login` | email + password → session |
| POST | `/auth/logout` | |
| POST | `/auth/activate` | `{code, password}` → activate account |
| POST | `/auth/forgot-password` · `/auth/reset-password` | token flow |
| GET | `/auth/me` | current user + role |

### Cases
| Method | Path | Purpose |
|---|---|---|
| GET | `/cases` | list; filters `phase`, `pocUserId`, `q`, `dueSoon`; paginated |
| POST | `/cases` | create from accepted offer → generates tasks, docs, notifications |
| GET | `/cases/:id` | full case detail incl. readiness object |
| PATCH | `/cases/:id` | edit dates/POC/flags → triggers deadline recalculation |
| POST | `/cases/:id/withdraw` | `{reason}` |
| POST | `/cases/:id/complete` | enforces BR-06, BR-08 |
| GET | `/cases/:id/readiness` | `{ready, blockers[]}` |
| GET | `/cases/:id/audit` | HR/ADMIN |

### Tasks
| Method | Path | Purpose |
|---|---|---|
| GET | `/tasks` | queue view; filters `assigneeRole`, `status`, `caseId`, `overdue` |
| PATCH | `/tasks/:id` | `{status?, notes?, assigneeUserId?}` |
| POST | `/tasks/:id/waive` | HR/ADMIN, `{reason}` |
| POST | `/tasks/:id/shift-due-date` | HR/ADMIN, `{days, reason}` (BR-03) |

### Documents
| Method | Path | Purpose |
|---|---|---|
| GET | `/cases/:id/documents` | requirements joined with current submissions |
| POST | `/cases/:id/documents` | `{requirementCode, fileId}` → submit / resubmit |
| POST | `/documents/:id/review` | `{decision, comment?}` — HR only |
| GET | `/document-requirements` | active requirement list |

### Forms
`GET|PUT /cases/:id/personal-info` · `GET|PUT /cases/:id/emergency-contacts` · `GET|PUT /cases/:id/breeze-card` · `POST /cases/:id/breeze-card/issue` (TRC/HR, `{cardSerialNumber}`)

### Signatures
`GET /cases/:id/signatures` · `POST /cases/:id/signatures` `{signatureType, signerName, evidenceFileId?}`

### Orientation
`GET|POST /orientation/sessions` · `GET|PATCH /orientation/sessions/:id` · `POST /orientation/sessions/:id/attendees` `{caseId}` · `PATCH /orientation/attendance/:id` (day-of checkboxes) · `POST /orientation/attendance/:id/complete` (BR-11)

### Reimbursements
`GET /cases/:id/reimbursements` · `POST /cases/:id/reimbursements` · `POST /reimbursements/:id/decision` `{decision, note?}` (BR-13)

### Files
`POST /files` (multipart) · `GET /files/:id` (policy-checked download)

### Admin
`GET|POST /admin/users` · `PATCH /admin/users/:id` · `POST /admin/users/:id/resend-invite` · `GET|POST|PATCH /admin/task-templates` · `GET|POST|PATCH /admin/document-requirements` · `GET|PATCH /admin/notification-templates` · `GET /admin/notifications` (delivery log + retry)

### Dashboard
`GET /dashboard` — returns a role-shaped payload (§11.1).

---

# PASS 3 — CODE

## 11. User Interface Requirements

Mobile-first, minimum supported width 360 px. WCAG 2.1 AA: keyboard-navigable, visible focus rings, labelled inputs, 4.5:1 contrast, status conveyed by text + icon (never color alone).

Global shell: top bar (logo, case number when in context, user menu), left nav collapsing to a bottom tab bar under 768 px, toast notifications, and a consistent empty state per list.

### 11.1 Dashboards by Role

**Intern — "My Onboarding"**
Progress ring (`completed / total` tasks) · phase stepper (Offer → Documents → Tech Prep → Orientation → Complete) · "Needs your attention" card listing open tasks and rejected documents sorted by due date, overdue in red with days-late · document upload list with per-item status chips · form cards (Personal Info, Emergency Contact, Breeze Card) with completion checkmarks · orientation date and location once scheduled · POC name and email.

**HR**
Counters (active cases, docs awaiting review, overdue items, orientation-ready) · table of cases with columns Intern, Department, Start Date, Phase, Docs, Tasks, Readiness, POC · a "Documents to review" work queue · "Ready for orientation" list.

**Service Desk / TRC**
A single flat queue table: Intern, Task, Due Date, Status, with inline status change and a notes field. Grouped by intern, sorted by due date, overdue pinned to the top. Bulk "mark in progress" / "mark complete" on selected rows.

**POC**
Card per assigned intern: name, start date, progress bar, blockers count, orientation date, workspace-prep task, and pending parking reimbursements needing a decision.

**Admin**
Everything HR has, plus user management, template editors, and the notification delivery log with retry.

### 11.2 Key Screens

- **Case detail** (HR/Admin): header with intern summary and readiness banner (green ready / amber blockers listed explicitly), tabs — Overview, Tasks, Documents, Forms, Signatures, Orientation, Reimbursements, Activity.
- **Document review**: file preview pane (inline PDF), decision buttons, comment box that becomes required when Reject or Request Correction is chosen.
- **Orientation day-of console**: one row per attendee with four toggle chips (Photo, Badge, Laptop, Credentials), fields for badge number and asset tag, and a Complete button that stays disabled with a tooltip explaining what's missing.
- **Signature capture**: four cards, each showing captured-by and timestamp when signed, an upload slot for a scanned copy, and a typed-name attestation box.

## 12. Non-Functional Requirements

### 12.1 Performance
Dashboard loads under 2 s at p95 with 100 active cases. Any list endpoint paginates at 25 with cursor-based paging. No N+1 queries — use Prisma `include`/`select` deliberately.

### 12.2 Availability
Single region, target 99.5% during business hours. Graceful degradation: if the email provider is down, notifications stay `QUEUED` and the app keeps working.

### 12.3 Security
- HTTPS only, HSTS, secure httpOnly cookies, CSRF tokens on mutations.
- Argon2id password hashing; minimum 12-character passwords checked against a common-password list.
- Role-based access enforced server-side on every request (§3.2). Add an integration test per role per protected endpoint.
- Parameterized queries only (Prisma default); no raw SQL string interpolation.
- File uploads: type sniffing, size cap, filename sanitization, no execution, downloads always `attachment`.
- PII minimization: date of birth and home address are the most sensitive fields stored; no SSN, no financial data. Restrict PII columns to HR/Admin and the owning intern.
- Audit log is append-only and retained 7 years.
- Security headers: CSP without `unsafe-inline`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`.
- Secrets from environment variables only; nothing committed.

### 12.4 Data Retention
Completed cases stay queryable for 3 years, then archive. Uploaded documents follow MARTA records retention — implement a soft-archive flag, not a hard delete.

### 12.5 Observability
Structured JSON logs with `requestId`, `userId`, `caseId`. `/api/health` checks database and storage connectivity. Metrics counters for notifications sent/failed and jobs run.

## 13. Implementation Phases and Acceptance Criteria

Ship in this order. Each phase must be green before the next starts.

**Phase 0 — Foundation**
Scaffold, Prisma schema for all §4 entities, migrations, seed data (§14), health endpoint, CI running lint + typecheck + tests.
*Accept:* `prisma migrate dev` and `seed` succeed on a clean database; `/api/health` returns 200.

**Phase 1 — Identity and Access**
Users, invite/activation, login/logout, password reset, session, `authorize()` policy module, app shell with role-based nav.
*Accept:* one seeded user per role can activate and log in; an integration test proves each role receives 403 on every endpoint denied in §3.2.

**Phase 2 — Case and Task Engine**
Case creation, task and document-requirement instantiation from templates, deadline math (§5.2), task status transitions, phase machine, readiness service, audit log.
*Accept:* creating a case with a start date 30 days out generates the full seeded checklist with correct due dates including weekend roll-forward; editing the start date recalculates open items only; BR-01 through BR-04 have named passing tests.

**Phase 3 — Documents and Forms**
Upload pipeline, submission versioning, HR review flow, Personal Info, Emergency Contact, Breeze Card application and issuance.
*Accept:* an intern uploads a PDF, HR requests a correction, the intern resubmits as version 2, HR approves, and the case advances to `TECH_PREP`; a `.exe` renamed to `.pdf` is rejected; BR-05 and BR-09 tested.

**Phase 4 — Notifications**
Template store, renderer, dedupe, queue, dispatcher worker, reminder jobs, admin delivery log.
*Accept:* case creation queues types 1, 2, 7, 8, 9, and 10; running `generateReminders` twice on the same day inserts reminder rows exactly once; a forced provider failure retries and then marks `FAILED` without losing the row.

**Phase 5 — Role Dashboards and Queues**
All five dashboards, Service Desk and TRC queues with bulk actions, POC view, case detail tabs.
*Accept:* each role sees only permitted data; overdue items sort to the top; the UI is usable at 360 px width.

**Phase 6 — Orientation, Signatures, Reimbursements**
Sessions, attendee assignment, day-of console, signature capture, parking reimbursement submit/approve, case completion.
*Accept:* completion is blocked with an explicit blocker list until BR-06, BR-07, BR-08, and BR-11 are all satisfied, then succeeds and sends type 13.

**Phase 7 — Hardening**
Security headers, rate limiting, accessibility audit, seed/demo polish, CSV export, README with runbook.
*Accept:* Playwright E2E covering §13.1 passes; `npm audit` shows no high or critical issues; axe reports no serious violations on the main screens.

### 13.1 End-to-End Happy Path (must pass as one Playwright test)

HR creates a case → intern activates from the emailed code → intern uploads three documents → HR approves all three → Service Desk completes four IT tasks → TRC completes the technology package and issues a Breeze Card after the intern applies → intern submits Personal Info and Emergency Contact → POC completes workspace prep → HR schedules orientation → HR runs the day-of checklist → HR captures four signatures → HR marks onboarding complete → the intern dashboard shows 100% and a completion notification exists.

## 14. Seed Data

### 14.1 Task Templates

| code | title | ownerRole | category | anchor | offset | blocking |
|---|---|---|---|---|---|---|
| `HR_RECORD_OFFER` | Record signed offer letter | HR | OFFER | OFFER_ACCEPTED_AT | 0 | ✓ |
| `INTERN_UPLOAD_SCHOOL_DOCS` | Upload university documents | INTERN | SCHOOL_DOCS | INTERNSHIP_START | −14 | ✓ |
| `HR_REVIEW_SCHOOL_DOCS` | Review university documents | HR | SCHOOL_DOCS | INTERNSHIP_START | −10 | ✓ |
| `IT_CREATE_EMAIL` | Create MARTA email account | SERVICE_DESK | IT_PROVISIONING | INTERNSHIP_START | −7 | ✓ |
| `IT_CREATE_MS_ACCOUNT` | Create Microsoft account | SERVICE_DESK | IT_PROVISIONING | INTERNSHIP_START | −7 | ✓ |
| `IT_PREPARE_LAPTOP` | Prepare laptop | SERVICE_DESK | IT_PROVISIONING | INTERNSHIP_START | −5 | ✓ |
| `IT_INSTALL_SOFTWARE` | Install required software | SERVICE_DESK | IT_PROVISIONING | INTERNSHIP_START | −3 | ✓ |
| `TRC_PREPARE_BREEZE_CARD` | Prepare Breeze Card | TRC | TRC_RESOURCES | INTERNSHIP_START | −5 | ✓ (when `needsBreezeCard`) |
| `TRC_PREPARE_TECH_PACKAGE` | Prepare technology package | TRC | TRC_RESOURCES | INTERNSHIP_START | −3 | ✓ |
| `INTERN_BREEZE_CARD_APPLICATION` | Complete Breeze Card application | INTERN | FORMS | INTERNSHIP_START | −10 | ✓ (when `needsBreezeCard`) |
| `POC_PREPARE_WORKSPACE` | Prepare intern workspace | POC | SUPERVISOR | INTERNSHIP_START | −2 | ✓ |
| `POC_MONITOR_ONBOARDING` | Monitor onboarding progress | POC | SUPERVISOR | INTERNSHIP_START | −1 | ✗ |
| `POC_PARKING_REIMBURSEMENT` | Set up parking reimbursement | POC | SUPERVISOR | INTERNSHIP_START | +5 | ✗ (when `needsParking`) |
| `INTERN_PERSONAL_INFO_FORM` | Complete Personal Information form | INTERN | FORMS | ORIENTATION_DATE | −3 | ✓ |
| `INTERN_EMERGENCY_CONTACT_FORM` | Complete Emergency Contact form | INTERN | FORMS | ORIENTATION_DATE | −3 | ✓ |
| `HR_COLLECT_SIGNATURES` | Collect four required signatures | HR | SIGNATURES | ORIENTATION_DATE | 0 | ✓ |
| `HR_SCHEDULE_ORIENTATION` | Schedule orientation | HR | ORIENTATION | INTERNSHIP_START | −7 | ✓ |
| `ORIENTATION_DAY_CHECKLIST` | Photo, badge, laptop, credentials | HR | ORIENTATION | ORIENTATION_DATE | 0 | ✓ |

### 14.2 Document Requirements

| code | name | required | due |
|---|---|---|---|
| `SCHOOL_ENROLLMENT_VERIFICATION` | Enrollment verification letter | ✓ | START − 14 |
| `SCHOOL_INTERNSHIP_AGREEMENT` | University internship agreement | ✓ | START − 14 |
| `UNOFFICIAL_TRANSCRIPT` | Unofficial transcript | ✓ | START − 14 |
| `WORK_AUTHORIZATION` | Work authorization documentation | ✓ | START − 10 |
| `SCHOOL_LEARNING_OBJECTIVES` | Learning objectives / course requirements | ✗ | START − 7 |

Allowed types for all: `application/pdf`, `application/msword`, `application/vnd.openxmlformats-officedocument.wordprocessingml.document`.

### 14.3 Demo Users

One per role (`hr@example.marta`, `intern@example.marta`, `servicedesk@`, `trc@`, `poc@`, `admin@`), plus three demo cases at different phases: one just created, one mid-documents with a rejected submission, one orientation-ready.

## 15. Open Questions and Stated Defaults

Implement the default. Flag with `// SPEC-GAP: Q<n>` and list in the README.

| # | Question | Default used |
|---|---|---|
| Q1 | What are the four required HR signatures, exactly? | Offer Acknowledgement, Policy Acknowledgement, Confidentiality Agreement, Badge & Equipment Receipt — stored as editable rows |
| Q2 | Who signs — the intern, HR, or both? | HR captures each signature and records the signer's typed name; a scanned copy may be attached |
| Q3 | Is MARTA SSO available for v1? | No. Email + password with activation code, behind the SSO seam in §9.1 |
| Q4 | Does the portal provision accounts, or only track them? | Only tracks; humans do the provisioning |
| Q5 | Exact list of university documents? | The five in §14.2; Admin can edit |
| Q6 | Parking reimbursement — does the portal pay? | No. It records, routes for approval, and hands off to finance |
| Q7 | Is the Breeze Card application an external form? | No. Built in-portal so status is trackable, per the SRS goal of reducing manual email |
| Q8 | Do interns without transit needs exist? | Yes — `needsBreezeCard` flag, default true |
| Q9 | Notification quiet hours / timezone? | All scheduling in `America/New_York`; reminders at 08:00 local |
| Q10 | Cohort onboarding (many interns at once)? | Out of scope for v1; the data model supports it via shared `OrientationSession` |

## 16. Success Criteria

The build is complete when, verified by automated tests and a demo walkthrough:

1. An intern completes every onboarding step in the portal without email attachments.
2. HR sees phase, document status, and readiness for every active case on one screen.
3. Service Desk and TRC receive their work automatically at case creation and can clear it from a single queue.
4. POCs receive the creation notice, weekly reminders, and monthly parking prompts without HR sending anything by hand.
5. Every required document is tracked from upload through approval, with correction cycles preserved.
6. Orientation readiness is a live, explainable value — when a case is not ready, the UI names the specific blockers.
7. Manual coordination email is measurably reduced: the 13 notification types in §6.1 fire automatically and are visible in the delivery log.
