# Frontend Build Prompt — Technology Intern Onboarding Portal

**Target:** UI/UX AI Agent
**Task:** Build the complete Next.js 15 frontend for the MARTA Technology Intern Onboarding Portal
**Backend:** Spring Boot 3.4 REST API (port 8080)
**Spec Reference:** `technology-intern-onboarding-portal-spec.md` and `IMPLEMENTATION-PLAN.md`
**Design Direction:** 1b — Transit Line (bold MARTA personality, phases as metro line, countdown hero)

---

## 1. Technology Stack

| Tool | Version | Purpose |
|------|---------|---------|
| Next.js | 15.x (App Router) | Framework |
| React | 19.x | UI library |
| TypeScript | 5.x (strict) | Type safety |
| Tailwind CSS | 4.x | Styling |
| shadcn/ui | latest | Component library |
| react-hook-form | latest | Form handling |
| Zod | latest | Validation schemas |
| TanStack Query | latest (React Query v5) | Server state management |
| lucide-react | latest | Icons |
| date-fns | latest | Date formatting |

---

## 2. Project Structure

```
frontend/
├── package.json
├── next.config.ts
├── tailwind.config.ts
├── tsconfig.json
├── components.json
├── src/
│   ├── app/
│   │   ├── globals.css
│   │   ├── layout.tsx
│   │   │
│   │   ├── (auth)/
│   │   │   ├── layout.tsx
│   │   │   ├── login/page.tsx
│   │   │   ├── activate/page.tsx
│   │   │   ├── forgot-password/page.tsx
│   │   │   └── reset-password/page.tsx
│   │   │
│   │   └── (app)/
│   │       ├── layout.tsx
│   │       ├── dashboard/page.tsx
│   │       ├── cases/
│   │       │   ├── page.tsx
│   │       │   └── [id]/page.tsx
│   │       ├── my-onboarding/page.tsx
│   │       ├── queue/page.tsx
│   │       ├── my-interns/page.tsx
│   │       ├── orientation/
│   │       │   ├── page.tsx
│   │       │   ├── [id]/page.tsx
│   │       │   └── new/page.tsx
│   │       └── admin/
│   │           ├── layout.tsx
│   │           ├── users/page.tsx
│   │           ├── templates/page.tsx
│   │           ├── templates/documents/page.tsx
│   │           └── notifications/page.tsx
│   │
│   ├── components/
│   │   ├── ui/
│   │   ├── layout/
│   │   │   ├── AppShell.tsx
│   │   │   ├── Sidebar.tsx
│   │   │   ├── BottomNav.tsx
│   │   │   ├── TopBar.tsx
│   │   │   └── UserMenu.tsx
│   │   ├── auth/
│   │   │   ├── LoginForm.tsx
│   │   │   ├── ActivateForm.tsx
│   │   │   └── ForgotPasswordForm.tsx
│   │   ├── dashboard/
│   │   │   ├── InternDashboard.tsx
│   │   │   ├── HrDashboard.tsx
│   │   │   ├── ServiceDeskDashboard.tsx
│   │   │   ├── PocDashboard.tsx
│   │   │   ├── AdminDashboard.tsx
│   │   │   ├── ProgressRing.tsx
│   │   │   ├── PhaseStepper.tsx
│   │   │   ├── StatCard.tsx
│   │   │   └── AttentionCard.tsx
│   │   ├── cases/
│   │   │   ├── CaseListTable.tsx
│   │   │   ├── CaseDetailHeader.tsx
│   │   │   ├── CaseTabs.tsx
│   │   │   ├── CaseOverview.tsx
│   │   │   ├── ReadinessBanner.tsx
│   │   │   ├── CreateCaseDialog.tsx
│   │   │   └── WithdrawCaseDialog.tsx
│   │   ├── tasks/
│   │   │   ├── TaskQueueTable.tsx
│   │   │   ├── TaskRow.tsx
│   │   │   ├── TaskStatusBadge.tsx
│   │   │   ├── BulkActionBar.tsx
│   │   │   ├── ShiftDueDateDialog.tsx
│   │   │   └── WaiveTaskDialog.tsx
│   │   ├── documents/
│   │   │   ├── DocumentList.tsx
│   │   │   ├── DocumentUpload.tsx
│   │   │   ├── DocumentStatusBadge.tsx
│   │   │   ├── ReviewDocumentDialog.tsx
│   │   │   ├── FilePreview.tsx
│   │   │   └── DocumentRequirementsList.tsx
│   │   ├── forms/
│   │   │   ├── PersonalInfoForm.tsx
│   │   │   ├── EmergencyContactForm.tsx
│   │   │   ├── BreezeCardForm.tsx
│   │   │   └── FormCard.tsx
│   │   ├── signatures/
│   │   │   ├── SignatureCard.tsx
│   │   │   ├── SignatureCapture.tsx
│   │   │   └── SignatureList.tsx
│   │   ├── orientation/
│   │   │   ├── SessionListTable.tsx
│   │   │   ├── SessionForm.tsx
│   │   │   ├── DayOfConsole.tsx
│   │   │   ├── AttendeeRow.tsx
│   │   │   └── ToggleChip.tsx
│   │   ├── reimbursements/
│   │   │   ├── ReimbursementList.tsx
│   │   │   ├── ReimbursementForm.tsx
│   │   │   ├── ReimbursementDecisionDialog.tsx
│   │   │   └── ReimbursementStatusBadge.tsx
│   │   ├── notifications/
│   │   │   ├── NotificationBell.tsx
│   │   │   ├── NotificationList.tsx
│   │   │   └── NotificationItem.tsx
│   │   ├── admin/
│   │   │   ├── UserTable.tsx
│   │   │   ├── CreateUserDialog.tsx
│   │   │   ├── TaskTemplateEditor.tsx
│   │   │   ├── DocumentRequirementEditor.tsx
│   │   │   ├── NotificationTemplateEditor.tsx
│   │   │   └── NotificationDeliveryLog.tsx
│   │   └── shared/
│   │       ├── EmptyState.tsx
│   │       ├── LoadingSpinner.tsx
│   │       ├── ErrorBoundary.tsx
│   │       ├── PageHeader.tsx
│   │       ├── ConfirmDialog.tsx
│   │       ├── DataTable.tsx
│   │       ├── CursorPagination.tsx
│   │       ├── SearchInput.tsx
│   │       ├── FilterDropdown.tsx
│   │       ├── StatusBadge.tsx
│   │       ├── DateDisplay.tsx
│   │       └── UserAvatar.tsx
│   │
│   ├── lib/
│   │   ├── api.ts
│   │   ├── auth.ts
│   │   ├── constants.ts
│   │   ├── utils.ts
│   │   └── validations.ts
│   │
│   ├── hooks/
│   │   ├── useAuth.ts
│   │   ├── useCases.ts
│   │   ├── useTasks.ts
│   │   ├── useDocuments.ts
│   │   ├── useForms.ts
│   │   ├── useSignatures.ts
│   │   ├── useOrientation.ts
│   │   ├── useReimbursements.ts
│   │   ├── useNotifications.ts
│   │   └── useDashboard.ts
│   │
│   ├── providers/
│   │   ├── AuthProvider.tsx
│   │   ├── QueryProvider.tsx
│   │   └── ThemeProvider.tsx
│   │
│   └── types/
│       ├── index.ts
│       ├── api.ts
│       └── enums.ts
│
├── public/
│   ├── logo.svg
│   └── placeholder.png
└── .env.local
```

---

## 3. Environment Variables

```env
NEXT_PUBLIC_API_URL=http://localhost:8080/api
NEXT_PUBLIC_APP_NAME=MARTA Onboarding Portal
```

---

## 4. API Client Setup

```typescript
// src/lib/api.ts
const API_BASE = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080/api';

class ApiError extends Error {
  constructor(
    public status: number,
    public data: { error: { code: string; message: string; requestId: string } }
  ) {
    super(data.error.message);
  }
}

async function apiFetch<T>(path: string, options?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      ...options?.headers,
    },
  });

  if (!response.ok) {
    const data = await response.json();
    throw new ApiError(response.status, data);
  }

  if (response.status === 204) return undefined as T;
  return response.json();
}

export const api = {
  get: <T>(path: string) => apiFetch<T>(path),
  post: <T>(path: string, body?: unknown) =>
    apiFetch<T>(path, {
      method: 'POST',
      body: body ? JSON.stringify(body) : undefined,
    }),
  put: <T>(path: string, body?: unknown) =>
    apiFetch<T>(path, {
      method: 'PUT',
      body: body ? JSON.stringify(body) : undefined,
    }),
  patch: <T>(path: string, body?: unknown) =>
    apiFetch<T>(path, {
      method: 'PATCH',
      body: body ? JSON.stringify(body) : undefined,
    }),
  delete: <T>(path: string) =>
    apiFetch<T>(path, { method: 'DELETE' }),
};
```

---

## 5. Type Definitions

```typescript
// src/types/enums.ts
export enum Role {
  INTERN = 'INTERN',
  HR = 'HR',
  SERVICE_DESK = 'SERVICE_DESK',
  TRC = 'TRC',
  POC = 'POC',
  ADMIN = 'ADMIN',
}

export enum UserStatus {
  INVITED = 'INVITED',
  ACTIVE = 'ACTIVE',
  DISABLED = 'DISABLED',
}

export enum CasePhase {
  OFFER_ACCEPTED = 'OFFER_ACCEPTED',
  DOCUMENTS = 'DOCUMENTS',
  TECH_PREP = 'TECH_PREP',
  ORIENTATION_SCHEDULED = 'ORIENTATION_SCHEDULED',
  ORIENTATION_COMPLETE = 'ORIENTATION_COMPLETE',
  COMPLETE = 'COMPLETE',
  WITHDRAWN = 'WITHDRAWN',
}

export enum TaskStatus {
  NOT_STARTED = 'NOT_STARTED',
  IN_PROGRESS = 'IN_PROGRESS',
  COMPLETED = 'COMPLETED',
  BLOCKED = 'BLOCKED',
  WAIVED = 'WAIVED',
}

export enum TaskCategory {
  OFFER = 'OFFER',
  SCHOOL_DOCS = 'SCHOOL_DOCS',
  IT_PROVISIONING = 'IT_PROVISIONING',
  TRC_RESOURCES = 'TRC_RESOURCES',
  SUPERVISOR = 'SUPERVISOR',
  FORMS = 'FORMS',
  SIGNATURES = 'SIGNATURES',
  ORIENTATION = 'ORIENTATION',
}

export enum SubmissionStatus {
  NOT_SUBMITTED = 'NOT_SUBMITTED',
  SUBMITTED = 'SUBMITTED',
  UNDER_REVIEW = 'UNDER_REVIEW',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  CORRECTION_REQUESTED = 'CORRECTION_REQUESTED',
}

export enum SignatureType {
  OFFER_ACKNOWLEDGEMENT = 'OFFER_ACKNOWLEDGEMENT',
  POLICY_ACKNOWLEDGEMENT = 'POLICY_ACKNOWLEDGEMENT',
  CONFIDENTIALITY_AGREEMENT = 'CONFIDENTIALITY_AGREEMENT',
  BADGE_AND_EQUIPMENT_RECEIPT = 'BADGE_AND_EQUIPMENT_RECEIPT',
}

export enum OrientationStatus {
  SCHEDULED = 'SCHEDULED',
  IN_PROGRESS = 'IN_PROGRESS',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED',
}

export enum ReimbursementStatus {
  SUBMITTED = 'SUBMITTED',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  PAID = 'PAID',
}

export enum NotificationStatus {
  QUEUED = 'QUEUED',
  SENDING = 'SENDING',
  SENT = 'SENT',
  FAILED = 'FAILED',
  CANCELLED = 'CANCELLED',
}

export enum ScanStatus {
  PENDING = 'PENDING',
  CLEAN = 'CLEAN',
  INFECTED = 'INFECTED',
  SKIPPED = 'SKIPPED',
}
```

```typescript
// src/types/index.ts
import {
  Role, UserStatus, CasePhase, TaskStatus, TaskCategory,
  SubmissionStatus, SignatureType, OrientationStatus,
  ReimbursementStatus, NotificationStatus, ScanStatus
} from './enums';

export interface User {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
  status: UserStatus;
  phone?: string;
  title?: string;
  lastLoginAt?: string;
  createdAt: string;
}

export interface OnboardingCase {
  id: string;
  caseNumber: string;
  internUser: User;
  pocUser?: User;
  hrOwnerUser: User;
  phase: CasePhase;
  school: string;
  program?: string;
  expectedGraduation?: string;
  department: string;
  workLocation?: string;
  internshipStartDate: string;
  internshipEndDate: string;
  offerAcceptedAt: string;
  needsParking: boolean;
  needsBreezeCard: boolean;
  orientationCompletedAt?: string;
  completedAt?: string;
  withdrawnAt?: string;
  createdAt: string;
}

export interface CaseDetail extends OnboardingCase {
  tasks: Task[];
  documents: DocumentSubmission[];
  personalInfo?: PersonalInfoForm;
  emergencyContacts: EmergencyContact[];
  breezeCard?: BreezeCardApplication;
  signatures: Signature[];
  orientationAttendance?: OrientationAttendance;
  reimbursements: ParkingReimbursement[];
  readiness: Readiness;
}

export interface Task {
  id: string;
  caseId: string;
  templateCode: string;
  title: string;
  description?: string;
  category: TaskCategory;
  assigneeRole: Role;
  assigneeUser?: User;
  status: TaskStatus;
  isBlocking: boolean;
  dueDate: string;
  startedAt?: string;
  completedAt?: string;
  completedByUser?: User;
  notes?: string;
  lastReminderSentAt?: string;
}

export interface DocumentRequirement {
  id: string;
  code: string;
  name: string;
  description?: string;
  isRequired: boolean;
  allowedMimeTypes: string[];
  maxSizeBytes: number;
  dueDate: string;
}

export interface DocumentSubmission {
  id: string;
  caseId: string;
  requirementCode: string;
  version: number;
  isCurrent: boolean;
  file: FileObject;
  status: SubmissionStatus;
  dueDate: string;
  submittedByUser: User;
  submittedAt: string;
  reviewedByUser?: User;
  reviewedAt?: string;
  reviewComment?: string;
}

export interface FileObject {
  id: string;
  originalName: string;
  mimeType: string;
  sizeBytes: number;
  scanStatus: ScanStatus;
}

export interface PersonalInfoForm {
  id: string;
  caseId: string;
  legalFirstName: string;
  legalMiddleName?: string;
  legalLastName: string;
  preferredName?: string;
  dateOfBirth: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  postalCode: string;
  personalEmail: string;
  mobilePhone: string;
  tshirtSize?: string;
  dietaryRestrictions?: string;
  submittedAt?: string;
  lockedAt?: string;
}

export interface EmergencyContact {
  id: string;
  caseId: string;
  contactOrder: number;
  fullName: string;
  relationship: string;
  primaryPhone: string;
  alternatePhone?: string;
  email?: string;
  addressLine1?: string;
  city?: string;
  state?: string;
  postalCode?: string;
  submittedAt?: string;
}

export interface BreezeCardApplication {
  id: string;
  caseId: string;
  applicantFullName: string;
  homeAddressLine1: string;
  city: string;
  state: string;
  postalCode: string;
  phone: string;
  commuteMethod: string;
  submittedAt?: string;
  status: SubmissionStatus;
  issuedAt?: string;
  cardSerialNumber?: string;
}

export interface Signature {
  id: string;
  caseId: string;
  signatureType: SignatureType;
  signedByUser: User;
  signerName: string;
  signedAt: string;
  evidenceFile?: FileObject;
}

export interface OrientationSession {
  id: string;
  title: string;
  sessionDate: string;
  startTime: string;
  endTime: string;
  location: string;
  capacity: number;
  facilitatorUser: User;
  status: OrientationStatus;
  notes?: string;
  attendeeCount: number;
}

export interface OrientationAttendance {
  id: string;
  sessionId: string;
  caseId: string;
  case: OnboardingCase;
  registeredAt: string;
  checkedInAt?: string;
  photoTakenAt?: string;
  badgePrintedAt?: string;
  badgeNumber?: string;
  laptopIssuedAt?: string;
  laptopAssetTag?: string;
  credentialsIssuedAt?: string;
  completedAt?: string;
  noShow: boolean;
}

export interface ParkingReimbursement {
  id: string;
  caseId: string;
  periodStart: string;
  periodEnd: string;
  amountCents: number;
  receiptFile: FileObject;
  description?: string;
  status: ReimbursementStatus;
  submittedByUser: User;
  submittedAt: string;
  decidedByUser?: User;
  decidedAt?: string;
  decisionNote?: string;
}

export interface Readiness {
  ready: boolean;
  blockers: string[];
}

export interface AuditLogEntry {
  id: string;
  actorUserId?: string;
  actorRole?: string;
  entityType: string;
  entityId: string;
  action: string;
  caseId?: string;
  changes?: { before: unknown; after: unknown };
  ipAddress?: string;
  createdAt: string;
}

export interface Notification {
  id: string;
  type: string;
  channel: string;
  subject: string;
  body: string;
  status: NotificationStatus;
  scheduledFor: string;
  sentAt?: string;
  readAt?: string;
}

export interface DashboardData {
  progress?: { completed: number; total: number };
  phase?: CasePhase;
  tasks?: Task[];
  documents?: DocumentSubmission[];
  personalInfo?: boolean;
  emergencyContacts?: boolean;
  breezeCard?: boolean;
  orientation?: OrientationSession;
  poc?: User;
  case?: OnboardingCase;

  activeCases?: number;
  docsAwaitingReview?: number;
  overdueItems?: number;
  orientationReady?: number;
  cases?: OnboardingCase[];

  queue?: Task[];

  assignedInterns?: Array<{
    case: OnboardingCase;
    progress: { completed: number; total: number };
    blockers: number;
    orientation?: OrientationSession;
    pendingReimbursements: number;
  }>;

  users?: User[];
  notificationLog?: Notification[];
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  currentPage: number;
  pageSize: number;
}
```

---

## 6. Constants and Helpers

```typescript
// src/lib/constants.ts
import { CasePhase, TaskStatus, SubmissionStatus, ReimbursementStatus, Role } from '@/types/enums';

export const CASE_PHASE_LABELS: Record<CasePhase, string> = {
  [CasePhase.OFFER_ACCEPTED]: 'Offer Accepted',
  [CasePhase.DOCUMENTS]: 'Documents',
  [CasePhase.TECH_PREP]: 'Tech Prep',
  [CasePhase.ORIENTATION_SCHEDULED]: 'Orientation Scheduled',
  [CasePhase.ORIENTATION_COMPLETE]: 'Orientation Complete',
  [CasePhase.COMPLETE]: 'Complete',
  [CasePhase.WITHDRAWN]: 'Withdrawn',
};

export const CASE_PHASE_STEPS = [
  CasePhase.OFFER_ACCEPTED,
  CasePhase.DOCUMENTS,
  CasePhase.TECH_PREP,
  CasePhase.ORIENTATION_SCHEDULED,
  CasePhase.ORIENTATION_COMPLETE,
  CasePhase.COMPLETE,
];

export const TASK_STATUS_CONFIG: Record<TaskStatus, { label: string; bg: string; color: string }> = {
  [TaskStatus.NOT_STARTED]: { label: 'Not started', bg: '#EEF1F4', color: '#5B6B7A' },
  [TaskStatus.IN_PROGRESS]: { label: 'In progress', bg: '#DEEDF9', color: '#0067B1' },
  [TaskStatus.COMPLETED]: { label: 'Completed', bg: '#DFF1E7', color: '#1E874B' },
  [TaskStatus.BLOCKED]: { label: 'Blocked', bg: '#FBF0D9', color: '#C77700' },
  [TaskStatus.WAIVED]: { label: 'Waived', bg: '#EDE7F6', color: '#6A4CB3' },
};

export const SUBMISSION_STATUS_CONFIG: Record<SubmissionStatus, { label: string; bg: string; color: string }> = {
  [SubmissionStatus.NOT_SUBMITTED]: { label: 'Not submitted', bg: '#FBE7E3', color: '#C0392B' },
  [SubmissionStatus.SUBMITTED]: { label: 'Submitted', bg: '#DEEDF9', color: '#0067B1' },
  [SubmissionStatus.UNDER_REVIEW]: { label: 'Under review', bg: '#DEEDF9', color: '#0067B1' },
  [SubmissionStatus.APPROVED]: { label: 'Approved', bg: '#DFF1E7', color: '#1E874B' },
  [SubmissionStatus.REJECTED]: { label: 'Rejected', bg: '#FBE7E3', color: '#C0392B' },
  [SubmissionStatus.CORRECTION_REQUESTED]: { label: 'Correction', bg: '#FBF0D9', color: '#C77700' },
};

export const REIMBURSEMENT_STATUS_CONFIG: Record<ReimbursementStatus, { label: string; bg: string; color: string }> = {
  [ReimbursementStatus.SUBMITTED]: { label: 'Submitted', bg: '#DEEDF9', color: '#0067B1' },
  [ReimbursementStatus.APPROVED]: { label: 'Approved', bg: '#DFF1E7', color: '#1E874B' },
  [ReimbursementStatus.REJECTED]: { label: 'Rejected', bg: '#FBE7E3', color: '#C0392B' },
  [ReimbursementStatus.PAID]: { label: 'Paid', bg: '#DFF1E7', color: '#1E874B' },
};

export const SIGNATURE_TYPE_LABELS: Record<string, string> = {
  OFFER_ACKNOWLEDGEMENT: 'Offer Acknowledgement',
  POLICY_ACKNOWLEDGEMENT: 'Policy Acknowledgement',
  CONFIDENTIALITY_AGREEMENT: 'Confidentiality Agreement',
  BADGE_AND_EQUIPMENT_RECEIPT: 'Badge & Equipment Receipt',
};

// Role-based navigation items
// Each item specifies which roles can see it
export const NAV_ITEMS = [
  {
    label: 'Dashboard',
    href: '/dashboard',
    icon: 'LayoutDashboard',
    roles: [Role.INTERN, Role.HR, Role.SERVICE_DESK, Role.TRC, Role.POC, Role.ADMIN],
  },
  {
    label: 'My Onboarding',
    href: '/my-onboarding',
    icon: 'ClipboardList',
    roles: [Role.INTERN],
  },
  {
    label: 'Cases',
    href: '/cases',
    icon: 'FolderOpen',
    roles: [Role.HR, Role.ADMIN],
  },
  {
    label: 'Queue',
    href: '/queue',
    icon: 'ListTodo',
    roles: [Role.SERVICE_DESK, Role.TRC],
  },
  {
    label: 'My Interns',
    href: '/my-interns',
    icon: 'Users',
    roles: [Role.POC],
  },
  {
    label: 'Orientation',
    href: '/orientation',
    icon: 'Calendar',
    roles: [Role.HR, Role.ADMIN],
  },
  {
    label: 'Admin',
    href: '/admin',
    icon: 'Settings',
    roles: [Role.ADMIN],
  },
];

// Document requirements from spec §14.2
export const DOCUMENT_REQUIREMENTS = [
  {
    code: 'SCHOOL_ENROLLMENT_VERIFICATION',
    name: 'Enrollment verification letter',
    isRequired: true,
    dueOffsetDays: -14,
    anchor: 'INTERNSHIP_START',
  },
  {
    code: 'SCHOOL_INTERNSHIP_AGREEMENT',
    name: 'University internship agreement',
    isRequired: true,
    dueOffsetDays: -14,
    anchor: 'INTERNSHIP_START',
  },
  {
    code: 'UNOFFICIAL_TRANSCRIPT',
    name: 'Unofficial transcript',
    isRequired: true,
    dueOffsetDays: -14,
    anchor: 'INTERNSHIP_START',
  },
  {
    code: 'WORK_AUTHORIZATION',
    name: 'Work authorization documentation',
    isRequired: true,
    dueOffsetDays: -10,
    anchor: 'INTERNSHIP_START',
  },
  {
    code: 'SCHOOL_LEARNING_OBJECTIVES',
    name: 'Learning objectives / course requirements',
    isRequired: false,
    dueOffsetDays: -7,
    anchor: 'INTERNSHIP_START',
  },
];

// MARTA brand colors
export const COLORS = {
  navy: '#003A5D',
  navyDark: '#002B45',
  blue: '#0067B1',
  orange: '#F5821F',
  green: '#1E874B',
  red: '#C0392B',
  yellow: '#C77700',
  gray: '#8a95a0',
  lightGray: '#E2E8EF',
  background: '#EEF3F7',
  white: '#FFFFFF',
};
```

```typescript
// src/lib/utils.ts
import { type ClassValue, clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatCurrency(cents: number): string {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
  }).format(cents / 100);
}

export function formatDate(date: string): string {
  return new Date(date).toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

export function formatDateTime(date: string): string {
  return new Date(date).toLocaleString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

export function isOverdue(dueDate: string): boolean {
  return new Date(dueDate) < new Date();
}

export function daysUntil(dueDate: string): number {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const due = new Date(dueDate);
  due.setHours(0, 0, 0, 0);
  return Math.ceil((due.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));
}

export function getInitials(firstName: string, lastName: string): string {
  return `${firstName[0]}${lastName[0]}`.toUpperCase();
}

export function canUserAccessRoute(userRole: Role, routeRoles: Role[]): boolean {
  return routeRoles.includes(userRole);
}
```

---

## 7. Validation Schemas (Zod)

```typescript
// src/lib/validations.ts
import { z } from 'zod';

export const loginSchema = z.object({
  email: z.string().email('Invalid email address'),
  password: z.string().min(1, 'Password is required'),
});

export const activateSchema = z.object({
  code: z.string().length(8, 'Code must be 8 characters'),
  password: z
    .string()
    .min(12, 'Password must be at least 12 characters')
    .regex(/[A-Z]/, 'Password must contain an uppercase letter')
    .regex(/[a-z]/, 'Password must contain a lowercase letter')
    .regex(/[0-9]/, 'Password must contain a number')
    .regex(/[^A-Za-z0-9]/, 'Password must contain a special character'),
  confirmPassword: z.string(),
}).refine((data) => data.password === data.confirmPassword, {
  message: 'Passwords do not match',
  path: ['confirmPassword'],
});

export const forgotPasswordSchema = z.object({
  email: z.string().email('Invalid email address'),
});

export const resetPasswordSchema = z.object({
  token: z.string().min(1, 'Token is required'),
  password: z
    .string()
    .min(12, 'Password must be at least 12 characters')
    .regex(/[A-Z]/, 'Password must contain an uppercase letter')
    .regex(/[a-z]/, 'Password must contain a lowercase letter')
    .regex(/[0-9]/, 'Password must contain a number')
    .regex(/[^A-Za-z0-9]/, 'Password must contain a special character'),
  confirmPassword: z.string(),
}).refine((data) => data.password === data.confirmPassword, {
  message: 'Passwords do not match',
  path: ['confirmPassword'],
});

export const createCaseSchema = z.object({
  internEmail: z.string().email(),
  school: z.string().min(1, 'School is required'),
  program: z.string().optional(),
  expectedGraduation: z.string().optional(),
  department: z.string().min(1, 'Department is required'),
  workLocation: z.string().optional(),
  internshipStartDate: z.string().min(1, 'Start date is required'),
  internshipEndDate: z.string().min(1, 'End date is required'),
  pocUserId: z.string().uuid().optional(),
  needsParking: z.boolean().default(false),
  needsBreezeCard: z.boolean().default(true),
  offerLetterFileId: z.string().uuid().optional(),
}).refine((data) => new Date(data.internshipEndDate) > new Date(data.internshipStartDate), {
  message: 'End date must be after start date',
  path: ['internshipEndDate'],
});

export const personalInfoSchema = z.object({
  legalFirstName: z.string().min(1, 'First name is required'),
  legalMiddleName: z.string().optional(),
  legalLastName: z.string().min(1, 'Last name is required'),
  preferredName: z.string().optional(),
  dateOfBirth: z.string().min(1, 'Date of birth is required'),
  addressLine1: z.string().min(1, 'Address is required'),
  addressLine2: z.string().optional(),
  city: z.string().min(1, 'City is required'),
  state: z.string().min(1, 'State is required'),
  postalCode: z.string().min(1, 'Postal code is required'),
  personalEmail: z.string().email('Invalid email'),
  mobilePhone: z.string().min(1, 'Phone number is required'),
  tshirtSize: z.string().optional(),
  dietaryRestrictions: z.string().optional(),
});

export const emergencyContactSchema = z.object({
  fullName: z.string().min(1, 'Name is required'),
  relationship: z.string().min(1, 'Relationship is required'),
  primaryPhone: z.string().min(1, 'Phone is required'),
  alternatePhone: z.string().optional(),
  email: z.string().email('Invalid email').optional().or(z.literal('')),
  addressLine1: z.string().optional(),
  city: z.string().optional(),
  state: z.string().optional(),
  postalCode: z.string().optional(),
});

export const breezeCardSchema = z.object({
  applicantFullName: z.string().min(1, 'Name is required'),
  homeAddressLine1: z.string().min(1, 'Address is required'),
  city: z.string().min(1, 'City is required'),
  state: z.string().min(1, 'State is required'),
  postalCode: z.string().min(1, 'Postal code is required'),
  phone: z.string().min(1, 'Phone is required'),
  commuteMethod: z.string().min(1, 'Commute method is required'),
});

export const signatureSchema = z.object({
  signatureType: z.string().min(1, 'Signature type is required'),
  signerName: z.string().min(1, 'Signer name is required'),
  evidenceFileId: z.string().uuid().optional(),
});

export const reviewDocumentSchema = z.object({
  decision: z.enum(['APPROVED', 'REJECTED', 'CORRECTION_REQUESTED']),
  comment: z.string().optional(),
}).refine(
  (data) => {
    if (data.decision !== 'APPROVED' && !data.comment) {
      return false;
    }
    return true;
  },
  { message: 'Comment is required for rejection or correction', path: ['comment'] }
);

export const reimbursementSchema = z.object({
  periodStart: z.string().min(1, 'Start date is required'),
  periodEnd: z.string().min(1, 'End date is required'),
  amountCents: z.number().positive('Amount must be positive'),
  receiptFileId: z.string().uuid('Receipt file is required'),
  description: z.string().optional(),
});

export const orientationSessionSchema = z.object({
  title: z.string().min(1, 'Title is required'),
  sessionDate: z.string().min(1, 'Date is required'),
  startTime: z.string().min(1, 'Start time is required'),
  endTime: z.string().min(1, 'End time is required'),
  location: z.string().min(1, 'Location is required'),
  capacity: z.number().positive('Capacity must be positive'),
  facilitatorUserId: z.string().uuid('Facilitator is required'),
  notes: z.string().optional(),
});

export const updateUserSchema = z.object({
  firstName: z.string().min(1).optional(),
  lastName: z.string().min(1).optional(),
  email: z.string().email().optional(),
  role: z.enum(['INTERN', 'HR', 'SERVICE_DESK', 'TRC', 'POC', 'ADMIN']).optional(),
  status: z.enum(['INVITED', 'ACTIVE', 'DISABLED']).optional(),
  phone: z.string().optional(),
  title: z.string().optional(),
});
```

---

## 8. Screen Specifications

### 8.1 Auth Pages

#### Login Page (`/login`)
- Centered card layout on navy background
- MARTA logo at top
- "Sign in to Onboarding Portal" heading
- Email input
- Password input
- "Sign In" button (full width, orange)
- "Forgot password?" link below
- Error toast on failure
- Redirects to `/dashboard` on success

#### Activate Page (`/activate`)
- Centered card layout
- "Activate Your Account" heading
- 8-character code input (auto-uppercase, monospace font)
- New password input with strength indicator
- Confirm password input
- "Activate Account" button
- Success message → redirect to `/login`

#### Forgot Password Page (`/forgot-password`)
- Centered card layout
- "Reset your password" heading
- Email input
- "Send Reset Link" button
- Success message: "Check your email for reset instructions"

#### Reset Password Page (`/reset-password`)
- Centered card layout
- New password input with strength indicator
- Confirm password input
- "Reset Password" button
- Success → redirect to `/login`

---

### 8.2 App Shell

#### TopBar
- Left: MARTA logo + "Onboarding Portal" text
- Center: Current page title or case number (when in case context)
- Right: Notification bell (with count badge) + User avatar dropdown
  - Profile
  - Logout

#### Sidebar (Desktop ≥ 768px)
- Fixed left, 244px width
- Dark navy background (#003A5D)
- MARTA logo at top
- Navigation items **filtered by user role** (see §6 NAV_ITEMS)
- Active item highlighted with orange (#F5821F) background
- User info at bottom (avatar, name, role)
- Collapsible to icons only on tablet

#### BottomNav (Mobile < 768px)
- Fixed bottom
- Same items as sidebar, filtered by role
- 4-5 tab icons with labels
- Active tab highlighted

#### Role-Based Navigation Logic
```typescript
// Filter navigation items based on user role
function getNavItemsForRole(userRole: Role) {
  return NAV_ITEMS.filter(item => item.roles.includes(userRole));
}
```

**What each role sees:**
| Role | Navigation Items |
|------|------------------|
| INTERN | Dashboard, My Onboarding |
| HR | Dashboard, Cases, Orientation |
| SERVICE_DESK | Dashboard, Queue |
| TRC | Dashboard, Queue |
| POC | Dashboard, My Interns |
| ADMIN | Dashboard, Cases, Orientation, Admin |

---

### 8.3 Intern Dashboard (`/dashboard` for INTERN)

**Design: 1b — Transit Line**
- Hero banner with gradient (#003A5D → #0067B1)
- Welcome message with intern name and role/department
- Days to start countdown
- Notification bell with badge

**Layout: Single column, stacked cards**

1. **Phase Stepper (Transit Line Style)**
   - Horizontal metro line with 5 stops
   - Stops: Offer → Documents → Tech Prep → Orientation → Complete
   - Current stop highlighted with orange (#F5821F)
   - Completed stops with checkmark
   - Line progress bar shows completion percentage

2. **Progress Ring + Next Up**
   - Left: SVG progress ring (63% example)
   - Right: Orange "Next up" card with overdue task
   - "Upload now →" CTA button

3. **Documents Card**
   - List of 5 document requirements (from spec §14.2):
     - Enrollment verification letter
     - University internship agreement
     - Unofficial transcript
     - Work authorization documentation
     - Learning objectives / course requirements
   - Per-item status chip (Not submitted, Correction, Under review, Approved)
   - **NO "Direct deposit form" or "Photo ID"** — these are not in the spec

4. **Forms Card**
   - Personal info: ✓ or incomplete
   - Emergency contacts: ✓ or incomplete
   - Breeze Card: ✓ or incomplete
   - Click to edit

5. **POC Card**
   - Dark navy background
   - POC avatar, name, title
   - POC email

6. **Orientation Card**
   - Date, time, location (once scheduled)
   - "Not yet scheduled" state

---

### 8.4 My Onboarding (`/my-onboarding`)

**Layout: Single column, centered max-width 760px**

1. **Header**
   - "My Onboarding" title
   - Items left count + percentage

2. **Progress Bar**
   - Full-width bar showing completion

3. **Next Up Hero** (if overdue)
   - Orange bordered card
   - Overdue task with description
   - "Upload document" button

4. **Documents Checklist**
   - Grouped list with status icons
   - Each item shows: icon, title, status badge
   - Overdue items in red

5. **Forms Checklist**
   - Same style as documents
   - Due dates shown

6. **Orientation Strip**
   - Dark navy card with date, time, location
   - "Add to calendar" link

---

### 8.5 HR Dashboard (`/dashboard` for HR)

**Layout: Stats row + table**

1. **Stats Row** (4 cards)
   - Active Cases (count)
   - Docs Awaiting Review (count, orange)
   - Overdue Items (count, red)
   - Ready for Orientation (count, green)

2. **Cases Table**
   - Columns: Case #, Intern, Department, Start Date, Phase, Readiness, POC
   - Phase shown as colored badge
   - Readiness: green checkmark or amber warning with blocker count
   - Click row → case detail

3. **Documents to Review Queue**
   - List of submissions with status `SUBMITTED` or `UNDER_REVIEW`
   - Click to review

---

### 8.6 Service Desk / TRC Dashboard (`/dashboard` for SERVICE_DESK/TRC)

**Layout: Flat queue table**

1. **Queue Table**
   - Columns: Intern, Task, Due Date, Status
   - Inline status change dropdown
   - Inline notes textarea
   - Overdue rows pinned to top with red background (#FDF4F2)
   - Sort by due date

2. **Bulk Actions Bar** (appears on row selection)
   - "Mark In Progress" button
   - "Mark Complete" button
   - Selected count display

---

### 8.7 POC Dashboard (`/dashboard` for POC)

**Layout: Card grid**

1. **Intern Cards** (one per assigned intern)
   - Intern name + start date
   - Progress bar (completed / total tasks)
   - Blockers count (red badge if > 0)
   - Orientation date (if scheduled)
   - Workspace prep task status
   - Pending parking reimbursements (count, click to decide)

---

### 8.8 Admin Dashboard (`/dashboard` for ADMIN)

**Layout: Extends HR dashboard + admin sections**

1. Everything HR has
2. **Quick Links**
   - User Management → `/admin/users`
   - Task Templates → `/admin/templates`
   - Document Requirements → `/admin/templates/documents`
   - Notification Templates → `/admin/notifications`
   - Notification Delivery Log → `/admin/notifications`

---

### 8.9 Case List (`/cases`)

**Layout: Full-width table**

1. **Filters Bar**
   - Search input (intern name, case number)
   - Phase dropdown filter
   - POC dropdown filter
   - "Due Soon" toggle

2. **Cases Table**
   - Columns: Case #, Intern, Department, Start Date, Phase, Readiness, POC, Created
   - Pagination (cursor-based, 25 per page)
   - Click row → case detail

3. **Create Case Button** (top right)
   - Opens `CreateCaseDialog`

---

### 8.10 Case Detail (`/cases/[id]`)

**Layout: Header + tabbed content**

#### Header
- Back link: "← Back to cases"
- Intern avatar, name, email, case number
- Phase badge
- Readiness banner:
  - Green: "Ready for Orientation" ✓
  - Amber: "Not Ready" + list of specific blockers
- Action buttons: Edit Dates, Withdraw, Complete (based on role/phase)

#### Tabs

**Overview Tab**
- Intern info (school, program, department, dates)
- POC info
- Key dates (start, end, offer accepted)
- Flags (needsParking, needsBreezeCard)

**Tasks Tab**
- Task list grouped by category
- Each task: title, assignee, status badge, due date, blocking indicator
- Status change dropdown (inline)
- Notes field (inline)
- HR actions: Waive, Shift Due Date

**Documents Tab**
- 5 document requirements (from spec §14.2):
  - Enrollment verification letter
  - University internship agreement
  - Unofficial transcript
  - Work authorization documentation
  - Learning objectives / course requirements
- Per requirement: current submission status
- Upload button for new/resubmit
- For HR: Review button opens review dialog
- **NO "Direct deposit form" or "Photo ID"**

**Forms Tab**
- Personal Info card → click to view/edit
- Emergency Contact card → click to view/edit (1-2 contacts)
- Breeze Card card → click to view/edit
- Each card shows completion status

**Signatures Tab**
- 4 signature cards (one per SignatureType):
  - Offer Acknowledgement
  - Policy Acknowledgement
  - Confidentiality Agreement
  - Badge & Equipment Receipt
- Each shows:
  - Type label
  - If signed: captured by (name + timestamp)
  - If not signed:
    - Upload slot for scanned copy
    - Typed-name attestation input
    - "Sign" button

**Orientation Tab**
- Session info (date, time, location) if assigned
- Attendance status
- Day-of checklist (if HR/ADMIN and orientation day)

**Reimbursements Tab** (only visible if `needsParking = true`)
- Reimbursement list with status badges
- Submit new reimbursement form
- Approve/reject actions (for POC/HR, never the submitter per BR-13)

**Activity Tab**
- Audit log table
- Columns: Date, Actor, Action, Details
- Sorted newest first
- HR/ADMIN only

---

### 8.11 Queue (`/queue`)

**Layout: Full-width table**

1. **Header**
   - "Service Desk Queue" or "TRC Queue" based on role
   - Subtitle: "Tech provisioning tasks across all active interns"

2. **Bulk Actions Bar** (appears on row selection)
   - Selected count
   - "Mark in progress" button
   - "Mark complete" button

3. **Queue Table**
   - Columns: checkbox, Intern, Task, Due, Status
   - Inline status dropdown
   - Overdue rows with red background
   - Checkboxes for bulk selection

---

### 8.12 My Interns (`/my-interns`)

**Layout: Card grid**

1. **Intern Cards** (one per assigned intern)
   - Intern avatar, name, start date
   - Progress bar (completed / total tasks)
   - Blockers count
   - Orientation date
   - Workspace prep task status
   - Pending parking reimbursements

---

### 8.13 Orientation Pages

#### Session List (`/orientation`)
- Table: Title, Date, Time, Location, Capacity, Attendees, Status
- Create Session button
- Click row → session detail

#### Session Detail (`/orientation/[id]`)
- Session info header
- Attendee list table
- Add attendee button (search by case number)

#### Day-of Console (`/orientation/[id]`)
- One row per attendee
- Columns:
  - Intern Name
  - Photo: ToggleChip (✓/✗)
  - Badge: ToggleChip (✓/✗) + Badge Number input
  - Laptop: ToggleChip (✓/✗) + Asset Tag input
  - Credentials: ToggleChip (✓/✗)
- "Complete" button:
  - Disabled with tooltip until all 4 items are done
  - BR-11: completedAt requires photoTakenAt, badgePrintedAt, laptopIssuedAt, credentialsIssuedAt

---

### 8.14 Admin Pages

#### Users (`/admin/users`)
- User table: Name, Email, Role, Status, Last Login
- Create User dialog (intern invite flow)
- Edit User dialog
- Resend Invite action
- Disable User action

#### Task Templates (`/admin/templates`)
- Template table: Code, Title, Owner, Category, Anchor, Offset, Blocking, Active
- Create/Edit template dialog

#### Document Requirements (`/admin/templates/documents`)
- Requirement table: Code, Name, Required, Due Anchor, Offset, Active
- Create/Edit requirement dialog

#### Notification Templates (`/admin/notifications`)
- Template table: Type, Channel, Active
- Edit template dialog (subject + body with `{{variable}}` placeholders)
- Delivery log tab:
  - Log table: Type, Recipient, Status, Scheduled, Sent, Error
  - Retry button for FAILED notifications

---

## 9. Component Specifications

### 9.1 ProgressRing
```tsx
// Props: completed: number, total: number, size?: number
// SVG circle with stroke-dasharray animation
// Center text: percentage
// Color: green if 100%, blue (#0067B1) otherwise
```

### 9.2 PhaseStepper (Transit Line Style)
```tsx
// Props: currentPhase: CasePhase
// Horizontal metro line with 5 stops
// Stops connected by line
// Current: orange (#F5821F) circle with white border
// Completed: green checkmark
// Future: gray circle
// Line progress bar shows completion
```

### 9.3 ReadinessBanner
```tsx
// Props: readiness: Readiness
// If ready: green background, checkmark icon, "Ready for Orientation"
// If not ready: amber background (#FFF8EC), warning icon, "Not Ready" + list of blockers
```

### 9.4 TaskStatusBadge
```tsx
// Props: status: TaskStatus
// Colored badge using TASK_STATUS_CONFIG
```

### 9.5 DocumentUpload
```tsx
// Props: requirement: DocumentRequirement, caseId: string
// Drag-and-drop zone OR click to browse
// File type validation (PDF, DOC, DOCX only)
// File size validation (max 10MB)
// Upload progress bar
// On success: invalidate query, show success toast
```

### 9.6 ToggleChip (Day-of Console)
```tsx
// Props: label: string, checked: boolean, onChange: (checked: boolean) => void
// Pill-shaped toggle
// Green (#1E874B) when checked, gray when unchecked
// Accessible: role="switch", aria-checked
```

### 9.7 DataTable
```tsx
// Props: columns: ColumnDef[], data: T[], pagination?: PaginationState
// Reusable table with:
// - Sorting (click column header)
// - Pagination (cursor-based)
// - Row click handler
// - Empty state
// - Loading skeleton
```

### 9.8 SignatureCard
```tsx
// Props: signature: Signature | null, signatureType: SignatureType
// If signed:
//   - Green checkmark
//   - Type label
//   - "Signed by {name} · {date}"
// If not signed:
//   - Yellow border
//   - Type label
//   - "Awaiting signature"
//   - Upload slot for scanned copy
//   - Typed-name attestation input
//   - "Sign" button
```

---

## 10. Responsive Design

| Breakpoint | Layout |
|------------|--------|
| < 640px | Single column, bottom nav, stacked cards |
| 640-768px | Single column, bottom nav, 2-column grid where space |
| 768-1024px | Sidebar visible, 2-column layouts |
| > 1024px | Full sidebar, 3-column layouts where appropriate |

**Minimum width:** 360px (spec requirement)

---

## 11. Accessibility (WCAG 2.1 AA)

- All interactive elements keyboard-navigable
- Visible focus rings (ring-2 ring-offset-2 ring-[#0067B1])
- Form inputs have associated labels
- Color contrast 4.5:1 minimum
- Status conveyed by text + icon (never color alone)
- `aria-label` on icon-only buttons
- `role="switch"` on toggle chips
- `aria-current="page"` on active nav items
- Screen reader announcements for toasts
- Skip-to-content link

---

## 12. Loading and Empty States

### Loading States
- Skeleton loaders for tables (3-5 rows)
- Skeleton loaders for cards
- Spinner for page transitions
- Button loading state during mutations

### Empty States
- Centered icon + message + optional action button
- Examples:
  - "No cases found" + Create Case button
  - "No tasks in queue" + illustration
  - "No documents uploaded yet" + Upload button
  - "No notifications" + bell icon

---

## 13. Error Handling

### API Errors
- 401 → Redirect to `/login`
- 403 → Toast: "You don't have permission"
- 404 → Toast: "Resource not found"
- 409 → Toast with specific message
- 422 → Inline form validation errors
- 500 → Toast: "Something went wrong"

### Form Validation
- Inline errors below each field
- Summary at top of form if many errors
- Submit button disabled until valid

---

## 14. TanStack Query Setup

```typescript
// src/providers/QueryProvider.tsx
'use client';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useState } from 'react';

export function QueryProvider({ children }: { children: React.ReactNode }) {
  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            staleTime: 30_000,
            retry: 1,
            refetchOnWindowFocus: false,
          },
          mutations: {
            onError: (error) => {
              // Global error handling
            },
          },
        },
      })
  );

  return (
    <QueryClientProvider client={queryClient}>
      {children}
    </QueryClientProvider>
  );
}
```

---

## 15. Key Hooks

```typescript
// src/hooks/useAuth.ts
export function useAuth() {
  const { data: user, isLoading, error } = useQuery({
    queryKey: ['auth', 'me'],
    queryFn: () => api.get<User>('/auth/me'),
    retry: false,
  });

  const login = useMutation({
    mutationFn: (data: LoginRequest) => api.post<LoginResponse>('/auth/login', data),
  });

  const logout = useMutation({
    mutationFn: () => api.post('/auth/logout'),
  });

  return { user, isLoading, error, login, logout };
}

// src/hooks/useCases.ts
export function useCases(filters?: CaseFilters) {
  return useQuery({
    queryKey: ['cases', filters],
    queryFn: () => {
      const params = new URLSearchParams();
      if (filters?.phase) params.set('phase', filters.phase);
      if (filters?.q) params.set('q', filters.q);
      return api.get<PageResponse<OnboardingCase>>(`/cases?${params}`);
    },
  });
}

export function useCaseDetail(id: string) {
  return useQuery({
    queryKey: ['cases', id],
    queryFn: () => api.get<CaseDetail>(`/cases/${id}`),
    enabled: !!id,
  });
}

// src/hooks/useTasks.ts
export function useTaskQueue(filters?: TaskFilters) {
  return useQuery({
    queryKey: ['tasks', filters],
    queryFn: () => {
      const params = new URLSearchParams();
      if (filters?.assigneeRole) params.set('assigneeRole', filters.assigneeRole);
      if (filters?.status) params.set('status', filters.status);
      if (filters?.overdue) params.set('overdue', 'true');
      return api.get<PageResponse<Task>>(`/tasks?${params}`);
    },
  });
}

export function useUpdateTask() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: string; data: UpdateTaskRequest }) =>
      api.patch<Task>(`/tasks/${id}`, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['tasks'] });
      queryClient.invalidateQueries({ queryKey: ['cases'] });
    },
  });
}
```

---

## 16. Build Commands

```bash
# Install dependencies
npm install

# Run development server
npm run dev

# Build for production
npm run build

# Run linter
npm run lint

# Run type checker
npm run typecheck

# Run tests
npm run test
```

---

## 17. Implementation Order

Build screens in this order:

1. **Auth pages** (login, activate, forgot-password, reset-password)
2. **App shell** (layout, sidebar with role filtering, topbar, bottom nav)
3. **Intern dashboard + My Onboarding** (Transit Line design)
4. **Case list + Case detail** (HR/Admin)
5. **Task queue** (Service Desk/TRC)
6. **Document upload + review** (with correct 5 documents)
7. **Forms** (Personal Info, Emergency Contact, Breeze Card)
8. **Signatures** (with typed attestation)
9. **POC dashboard** (My Interns)
10. **Orientation** (sessions, day-of console with toggle chips)
11. **Reimbursements** (submit, approve/reject)
12. **Admin pages** (users, templates, notifications)
13. **Polish** (loading states, empty states, error handling, mobile)

---

## 18. Prototype Reference

The `frontend/` directory contains two HTML prototype files for visual reference:
- `MARTA Portal.dc.html` — Interactive multi-screen prototype
- `MARTA Onboarding.dc.html` — 3 design direction options

**Use these as visual reference only.** The actual implementation uses Next.js 15, not React prototypes.

**Chosen design direction:** 1b — Transit Line (bold MARTA personality, phases as metro line, countdown hero)
