# MARTA Technology Intern Onboarding Portal — Progress Tracker

## Overview
Building a full-stack onboarding portal for MARTA's Technology Interns.
- **Backend:** Spring Boot 3.4, Java 21, Maven, Spring Data JPA, Flyway, PostgreSQL 16
- **Frontend:** Next.js 16.2.12, TypeScript, Tailwind CSS v4.3.3
- **Spec:** `technology-intern-onboarding-portal-spec.md` (860 lines)
- **UI Prompt:** `UI.md` — frontend build prompt with corrected doc list, role-based nav, screen specs
- **Impl Plan:** `IMPLEMENTATION-PLAN.md` — full backend+frontend implementation plan

## Architecture
```
┌─────────────┐     HTTP/JSON     ┌─────────────────┐     JDBC     ┌────────────┐
│  Next.js 16  │ ◄──────────────► │  Spring Boot 3.4 │ ◄──────────► │ PostgreSQL │
│   :3000      │   (via proxy)    │     :8080        │              │   :5432    │
└─────────────┘                   └─────────────────┘              └────────────┘
```
Frontend proxies `/api/*` → backend via `next.config.ts` rewrites (same-origin, no CORS needed).

## Design Direction
**1b — Transit Line** — MARTA's identity as an interconnected transit system. Bold, metro-inspired layout with phase progress as a transit line, countdown hero, clean status chips. Brand tokens: navy `#003A5D`, blue `#0067B1`, orange `#F5821F`, fonts Archivo + Public Sans.

---

## Backend — COMPLETE

### Phase 0: Foundation
- Spring Boot 3.4.1 project in `backend/` with Maven
- `pom.xml`: spring-boot-starter-web, spring-boot-starter-data-jpa, spring-boot-starter-security, spring-boot-starter-validation, spring-boot-starter-thymeleaf, postgresql, flyway, lombok, springdoc-openapi, jjwt, aws-java-sdk-s3
- `application.yml`: PostgreSQL config, JWT config (15min access / 7day refresh), S3 config, flyway enabled
- `backend/Dockerfile`: Multi-stage (Maven build + JRE 27 runtime)

### Entities (17 JPA entities)
- `User`, `Program`, `Cohort`, `Case` (case_entity table), `CaseAssignment`
- `Task`, `Document`, `DocumentTemplate`, `Form`, `SignatureRequest`
- `InternSignature`, `OrientationChecklist`, `Reimbursement`, `Notification`
- `DocumentDownload`, `InternPhaseProgress`
- Base class `Auditable` with createdAt/updatedAt/createdBy/updatedBy

### Repositories (16 Spring Data repos)
- All use `@Query` annotations for `caseEntity.id` navigation (not `case.id` — JPA column name issue)
- `UserRepository`, `CaseRepository`, `TaskRepository`, `DocumentRepository`, `FormRepository`
- `SignatureRequestRepository`, `InternSignatureRepository`, `OrientationChecklistRepository`
- `ReimbursementRepository`, `NotificationRepository`, `ProgramRepository`, `CohortRepository`
- `DocumentTemplateRepository`, `CaseAssignmentRepository`, `DocumentDownloadRepository`
- `InternPhaseProgressRepository`
- `TaskRepository` has `findUpcomingAssignedToUser` and `findOverdueAssignedToUser` for assignment-scoped queries

### Migrations (Flyway)
- `V1__create_all_tables.sql` — full schema with CHECK constraints, indexes
- `V2__seed_data.sql` — 3 users (admin@, poc@, intern1@, intern2@, intern3@), programs, cohorts, cases, tasks, documents, forms, signatures, orientations

### Auth (JWT)
- `JwtUtil` — generate access (15min) + refresh (7day) tokens with `typ` claim (`access`/`refresh`)
- `JwtAuthenticationFilter` — once-per-request filter
- `CustomUserDetailsService` + `UserDetailsImpl` — load by email
- `AuthService` — activate, login (returns access + refresh tokens), refresh (rejects non-refresh tokens), forgot/reset password, `me()` for server-authoritative identity

### Authorization — Authorizer (spec §3.2 compliant)
- **`Action` enum** — 21 capabilities mirroring the spec matrix row-for-row: `CASE_VIEW`, `CASE_CREATE`, `CASE_EDIT`, `CASE_COMPLETE`, `DOCUMENT_UPLOAD`, `DOCUMENT_REVIEW`, `DOCUMENT_DELETE`, `FORM_SUBMIT`, `FORM_VIEW`, `TASK_VIEW`, `TASK_CREATE`, `TASK_UPDATE`, `TASK_DELETE`, `SIGNATURE_CAPTURE_HR`, `SIGNATURE_SIGN_AS_INTERN`, `ORIENTATION_SCHEDULE`, `ORIENTATION_RECORD`, `REIMBURSEMENT_SUBMIT`, `REIMBURSEMENT_APPROVE`, `USER_MANAGE`, `AUDIT_VIEW`
- **`Authorizer`** — single `require(Action, caseId)` entry point, resource-aware, checks role + ownership/assignment. Uses `ownsCase()` for INTERN, `isAssignedTo()` for POC/Service Desk/TRC. Returns 404 (not 403) for hidden resources.
- **Child-resource resolution**: `caseIdOfTask()`, `caseIdOfDocument()`, `caseOfForm()`, `caseIdOfSignature()`, `caseIdOfReimbursement()` — loads actual parent case from DB, never trusts path segment
- **Capability set** built per-role in `AuthService.buildCapabilities()` and returned with `/auth/me`

### Controllers & Services
All controllers now use `Authorizer` (not the old `Policy`).

| Controller | Endpoint | Auth |
|---|---|---|
| `AuthController` | `POST /api/auth/login` | public |
| | `GET /api/auth/me` | authenticated (returns identity + capabilities) |
| | `POST /api/auth/refresh` | refresh token required |
| | `POST /api/auth/activate`, `/forgot-password`, `/reset-password` | public |
| `CaseController` | `GET /api/cases` | role-filtered list |
| | `GET /api/cases/{id}` | `require(CASE_VIEW, id)` |
| | `POST /api/cases` | `require(CASE_CREATE)` — HR/ADMIN |
| | `PATCH /api/cases/{id}` | `require(CASE_EDIT, id)` — HR only |
| | `DELETE /api/cases/{id}` | ADMIN only |
| | `GET /api/cases/templates` | HR/ADMIN |
| `GlobalTaskController` | `GET /api/tasks/upcoming` | assignment-scoped |
| | `GET /api/tasks/overdue` | assignment-scoped |
| | `GET /api/tasks/{id}` | `require(TASK_VIEW, caseIdOf(id))` |
| | `PATCH /api/tasks/{id}` | `require(TASK_UPDATE, caseIdOf(id))` |
| `TaskController` | `GET /api/cases/{caseId}/tasks` | `require(CASE_VIEW, caseId)` |
| | `POST /api/cases/{caseId}/tasks` | `require(TASK_CREATE, caseId)` |
| | `PATCH .../tasks/{id}` | `require(TASK_UPDATE, caseIdOf(id))` |
| | `DELETE .../tasks/{id}` | HR/ADMIN |
| `DocumentController` | `GET .../documents`, `/required`, `/{id}` | `require(CASE_VIEW, caseId/caseIdOf(id))` |
| | `POST .../documents` | HR/ADMIN |
| | `POST .../documents/{id}/upload` | `require(DOCUMENT_UPLOAD, caseIdOf(id))` |
| | `PATCH .../documents/{id}` | `require(DOCUMENT_REVIEW, caseIdOf(id))` |
| | `DELETE .../documents/{id}` | HR/ADMIN |
| `FormController` | `GET .../forms`, `/{id}` | `require(FORM_VIEW, caseId/caseIdOf(id))` |
| | `POST .../forms` | HR/ADMIN |
| | `PATCH .../forms/{id}` | `require(FORM_SUBMIT, caseIdOf(id))` |
| | `DELETE .../forms/{id}` | HR/ADMIN |
| `SignatureController` | `GET .../signatures`, `/{id}` | `require(CASE_VIEW, caseId/caseIdOf(id))` |
| | `POST .../signatures/{id}/sign` | `require(SIGNATURE_SIGN_AS_INTERN, caseIdOf(id))` |
| `ReimbursementController` | `GET .../reimbursements` | `require(CASE_VIEW, caseId)` |
| | `GET /api/interns/{id}/reimbursements` | self, HR, ADMIN, or assigned POC |
| | `POST .../reimbursements` | `require(REIMBURSEMENT_SUBMIT, caseId)` |
| | `PATCH /api/reimbursements/{id}/review` | `require(REIMBURSEMENT_APPROVE, caseIdOf(id))` |
| `OrientationController` | `GET .../intern/{id}/cohort/{id}` | self, HR, ADMIN, or assigned POC |
| | `GET .../cohort/{id}` | HR/ADMIN |
| | `PATCH .../orientation/{id}` | HR/ADMIN |
| `NotificationController` | `GET /api/notifications` | self only |
| | `PATCH .../notifications/{id}/read` | recipient must be caller |
| `CohortController` | `GET /api/cohorts/current` | authenticated |
| `DashboardController` | `GET /api/dashboard` | role-based dispatch |
| `AdminController` | `/api/admin/**` | ADMIN only |

### Notification Scheduler
- Overdue task notifications hourly
- Due reminders daily at 9AM

### Docker
- `docker-compose.yml`: postgres:16-alpine (`:5432`) + Spring Boot app (`:8080`)
- Health checks, auto-migrates via Flyway on startup

---

## Frontend — COMPLETE (with permission fixes)

### Project Setup
- Initialized in `frontend-app/` with Next.js 16.2.12 + TypeScript + Tailwind CSS v4.3.3
- `globals.css`: `@import "tailwindcss"` + `@theme` block with all MARTA tokens (v4 format)
- `next.config.ts`: API proxy rewriting `/api/*` → backend

### Shared Infrastructure
- **`src/lib/api.ts`** — API client with JWT interceptor, 401 auto-refresh (de-duplicated), `setTokens`/`clearTokens` for access + refresh tokens, `DashboardResponse` interface
- **`src/lib/auth-context.tsx`** — AuthProvider calls `GET /api/auth/me` on mount (server-authoritative identity), provides `can(capability)` for UI gating, stores tokens + user
- **`src/components/Sidebar.tsx`** — Role-based nav filtering
- **`src/components/AppLayout.tsx`** — Auth guard
- **`src/components/RequireRole.tsx`** — Route guard, redirects to /dashboard if role doesn't match

### Route Groups (role-based guards)
- `src/app/(management)/layout.tsx` → `RequireRole roles={["HR","ADMIN"]}` — wraps cases/, orientation/
- `src/app/(queue)/layout.tsx` → `RequireRole roles={["SERVICE_DESK","TRC"]}` — wraps queue/
- `src/app/(admin)/layout.tsx` → `RequireRole roles={["ADMIN"]}` — wraps admin/

### Pages
| Page | Path | Roles | Status |
|---|---|---|---|
| Login | `/login` | All | DONE — calls `/api/auth/login`, stores both tokens |
| Root | `/` | — | Redirects to /dashboard or /login |
| Dashboard | `/dashboard` | All | DONE — calls `GET /api/dashboard`, renders role-specific views (Intern phases, HR stats, POC intern cards, Service Desk counts, Admin counts) |
| My Onboarding | `/onboarding` | Intern | DONE |
| Cases | `/cases` | HR, Admin | DONE — `+ New case` gated on `CASE_CREATE` capability |
| Case Detail | `/cases/[id]` | HR, Admin | DONE (6 tabs) |
| Queue | `/queue` | Service Desk, TRC | DONE — calls `GET /api/tasks/upcoming` + `PATCH /api/tasks/{id}` (real endpoints) |
| Orientation | `/orientation` | HR, Admin | DONE — calls `GET /api/cohorts/current` (real endpoint), chips gated on `ORIENTATION_RECORD` |

### Build Status
- `npm run build` passes — all pages compile, TypeScript clean
- Tailwind v4 output verified: MARTA colors present in emitted CSS (23KB stylesheet)

---

## Roles & Capabilities
The server returns a `capabilities` set per role via `/api/auth/me`. UI derives buttons from capabilities, not role strings.

| Role | Capabilities |
|---|---|
| ADMIN | All (superset of HR) |
| HR | CASE_VIEW/CREATE/EDIT/COMPLETE, DOCUMENT_UPLOAD/REVIEW/DELETE, FORM_VIEW/SUBMIT, TASK_VIEW/CREATE/UPDATE/DELETE, SIGNATURE_CAPTURE_HR, ORIENTATION_SCHEDULE/RECORD, REIMBURSEMENT_APPROVE |
| POC | CASE_VIEW, TASK_VIEW/UPDATE, FORM_VIEW, REIMBURSEMENT_APPROVE |
| SERVICE_DESK | CASE_VIEW, TASK_VIEW/UPDATE, FORM_VIEW |
| TRC | CASE_VIEW, TASK_VIEW/UPDATE, FORM_VIEW |
| INTERN | CASE_VIEW, TASK_VIEW, FORM_VIEW, DOCUMENT_UPLOAD, FORM_SUBMIT, SIGNATURE_SIGN_AS_INTERN, REIMBURSEMENT_SUBMIT |

## Case Phases (transit line)
1. Documents — Collect required forms (21 total: 7 HR, 7 Service Desk, 3 IT, 4 Finance, 1 POC)
2. Tech Prep — POC creates tasks (hardware/software/training/office setup)
3. Orientation — Day-of execution (checklist + orientation meeting)
4. Complete — 3 business days after start

---

## File Map
```
intern-onboarding/
├── technology-intern-onboarding-portal-spec.md
├── IMPLEMENTATION-PLAN.md
├── UI.md
├── docker-compose.yml
├── progress.md
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/marta/onboarding/
│       ├── MartaInternOnboardingApplication.java
│       ├── config/          # SecurityConfig, CorsConfig, JpaConfig, S3Config
│       ├── security/        # JwtUtil (access+refresh), JwtFilter, CustomUserDetailsService
│       ├── domain/          # 17 JPA entities + Auditable
│       ├── repository/      # 16+ repos (with assignment-scoped queries)
│       ├── service/         # 11 services
│       ├── controller/      # 13 controllers (incl. GlobalTaskController, CohortController)
│       ├── dto/             # Request/Response DTOs per module
│       ├── policy/          # Action enum, Authorizer (resource-aware)
│       ├── exception/       # GlobalExceptionHandler, custom exceptions
│       ├── scheduler/       # NotificationScheduler
│       └── mail/            # EmailService, templates
├── backend/src/main/resources/
│   ├── application.yml
│   ├── db/migration/
│   │   ├── V1__create_all_tables.sql
│   │   └── V2__seed_data.sql
│   └── templates/
└── frontend-app/
    ├── globals.css           # Tailwind v4 @theme with MARTA tokens
    ├── next.config.ts        # API proxy
    └── src/
        ├── app/
        │   ├── layout.tsx
        │   ├── page.tsx      # Root redirect
        │   ├── globals.css
        │   ├── login/page.tsx
        │   ├── dashboard/page.tsx
        │   ├── onboarding/page.tsx
        │   ├── (management)/
        │   │   ├── layout.tsx    # RequireRole HR/ADMIN
        │   │   ├── cases/
        │   │   │   ├── page.tsx
        │   │   │   └── [id]/page.tsx
        │   │   └── orientation/page.tsx
        │   ├── (queue)/
        │   │   ├── layout.tsx    # RequireRole SERVICE_DESK/TRC
        │   │   └── queue/page.tsx
        │   └── (admin)/
        │       └── layout.tsx    # RequireRole ADMIN
        ├── components/
        │   ├── Sidebar.tsx
        │   ├── AppLayout.tsx
        │   └── RequireRole.tsx
        └── lib/
            ├── api.ts            # API client + interfaces + token refresh
            └── auth-context.tsx  # AuthProvider with /me + can()
```

## Remaining Work
- `/admin` page (user management, cohort management) — route group guard exists, no page content
- Forms tab in Case Detail — currently shows "coming soon"
- End-to-end test with running backend
- Audit log entity (spec mentions it, not yet implemented)
