# Frontend Build Prompt — Technology Intern Onboarding Portal

**Target:** UI/UX AI Agent
**Task:** Build the complete Next.js 15 frontend for the MARTA Technology Intern Onboarding Portal
**Backend:** Spring Boot 3.4 REST API (port 8080)
**Spec Reference:** `technology-intern-onboarding-portal-spec.md` and `IMPLEMENTATION-PLAN.md`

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
├── components.json              # shadcn/ui config
├── src/
│   ├── app/
│   │   ├── globals.css
│   │   ├── layout.tsx           # Root layout (providers)
│   │   │
│   │   ├── (auth)/              # Public auth routes
│   │   │   ├── layout.tsx       # Auth layout (centered card)
│   │   │   ├── login/
│   │   │   │   └── page.tsx
│   │   │   ├── activate/
│   │   │   │   └── page.tsx
│   │   │   ├── forgot-password/
│   │   │   │   └── page.tsx
│   │   │   └── reset-password/
│   │   │       └── page.tsx
│   │   │
│   │   └── (app)/               # Protected app routes
│   │       ├── layout.tsx       # App shell (sidebar + topbar)
│   │       ├── dashboard/
│   │       │   └── page.tsx
│   │       ├── cases/
│   │       │   ├── page.tsx     # HR/Admin case list
│   │       │   └── [id]/
│   │       │       └── page.tsx # Case detail (tabbed)
│   │       ├── my-onboarding/
│   │       │   └── page.tsx     # Intern view
│   │       ├── queue/
│   │       │   └── page.tsx     # Service Desk / TRC queue
│   │       ├── my-interns/
│   │       │   └── page.tsx     # POC view
│   │       ├── orientation/
│   │       │   ├── page.tsx     # Session list
│   │       │   ├── [id]/
│   │       │   │   └── page.tsx # Session detail + day-of console
│   │       │   └── new/
│   │       │       └── page.tsx # Create session
│   │       └── admin/
│   │           ├── layout.tsx   # Admin sub-layout
│   │           ├── users/
│   │           │   └── page.tsx
│   │           ├── templates/
│   │           │   ├── page.tsx # Task templates
│   │           │   └── documents/
│   │           │       └── page.tsx
│   │           └── notifications/
│   │               └── page.tsx
│   │
│   ├── components/
│   │   ├── ui/                  # shadcn/ui primitives
│   │   │   ├── button.tsx
│   │   │   ├── card.tsx
│   │   │   ├── dialog.tsx
│   │   │   ├── dropdown-menu.tsx
│   │   │   ├── form.tsx
│   │   │   ├── input.tsx
│   │   │   ├── label.tsx
│   │   │   ├── select.tsx
│   │   │   ├── table.tsx
│   │   │   ├── tabs.tsx
│   │   │   ├── toast.tsx
│   │   │   ├── badge.tsx
│   │   │   ├── avatar.tsx
│   │   │   ├── separator.tsx
│   │   │   ├── skeleton.tsx
│   │   │   ├── progress.tsx
│   │   │   ├── tooltip.tsx
│   │   │   ├── popover.tsx
│   │   │   ├── command.tsx
│   │   │   ├── sheet.tsx
│   │   │   └── scroll-area.tsx
│   │   │
│   │   ├── layout/
│   │   │   ├── AppShell.tsx     # Main app layout wrapper
│   │   │   ├── Sidebar.tsx      # Left nav (desktop)
│   │   │   ├── BottomNav.tsx    # Bottom tabs (mobile < 768px)
│   │   │   ├── TopBar.tsx       # Top bar with logo, user menu
│   │   │   └── UserMenu.tsx     # Avatar dropdown (profile, logout)
│   │   │
│   │   ├── auth/
│   │   │   ├── LoginForm.tsx
│   │   │   ├── ActivateForm.tsx
│   │   │   └── ForgotPasswordForm.tsx
│   │   │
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
│   │   │
│   │   ├── cases/
│   │   │   ├── CaseListTable.tsx
│   │   │   ├── CaseDetailHeader.tsx
│   │   │   ├── CaseTabs.tsx
│   │   │   ├── CaseOverview.tsx
│   │   │   ├── ReadinessBanner.tsx
│   │   │   ├── CreateCaseDialog.tsx
│   │   │   └── WithdrawCaseDialog.tsx
│   │   │
│   │   ├── tasks/
│   │   │   ├── TaskQueueTable.tsx
│   │   │   ├── TaskRow.tsx
│   │   │   ├── TaskStatusBadge.tsx
│   │   │   ├── BulkActionBar.tsx
│   │   │   ├── ShiftDueDateDialog.tsx
│   │   │   └── WaiveTaskDialog.tsx
│   │   │
│   │   ├── documents/
│   │   │   ├── DocumentList.tsx
│   │   │   ├── DocumentUpload.tsx
│   │   │   ├── DocumentStatusBadge.tsx
│   │   │   ├── ReviewDocumentDialog.tsx
│   │   │   ├── FilePreview.tsx
│   │   │   └── DocumentRequirementsList.tsx
│   │   │
│   │   ├── forms/
│   │   │   ├── PersonalInfoForm.tsx
│   │   │   ├── EmergencyContactForm.tsx
│   │   │   ├── BreezeCardForm.tsx
│   │   │   └── FormCard.tsx      # Wrapper with completion checkmark
│   │   │
│   │   ├── signatures/
│   │   │   ├── SignatureCard.tsx
│   │   │   ├── SignatureCapture.tsx
│   │   │   └── SignatureList.tsx
│   │   │
│   │   ├── orientation/
│   │   │   ├── SessionListTable.tsx
│   │   │   ├── SessionForm.tsx
│   │   │   ├── DayOfConsole.tsx
│   │   │   ├── AttendeeRow.tsx
│   │   │   └── ToggleChip.tsx
│   │   │
│   │   ├── reimbursements/
│   │   │   ├── ReimbursementList.tsx
│   │   │   ├── ReimbursementForm.tsx
│   │   │   ├── ReimbursementDecisionDialog.tsx
│   │   │   └── ReimbursementStatusBadge.tsx
│   │   │
│   │   ├── notifications/
│   │   │   ├── NotificationBell.tsx
│   │   │   ├── NotificationList.tsx
│   │   │   └── NotificationItem.tsx
│   │   │
│   │   ├── admin/
│   │   │   ├── UserTable.tsx
│   │   │   ├── CreateUserDialog.tsx
│   │   │   ├── TaskTemplateEditor.tsx
│   │   │   ├── DocumentRequirementEditor.tsx
│   │   │   ├── NotificationTemplateEditor.tsx
│   │   │   └── NotificationDeliveryLog.tsx
│   │   │
│   │   └── shared/
│   │       ├── EmptyState.tsx
│   │       ├── LoadingSpinner.tsx
│   │       ├── ErrorBoundary.tsx
│   │       ├── PageHeader.tsx
│   │       ├── ConfirmDialog.tsx
│   │       ├── DataTable.tsx      # Reusable table with sorting/pagination
│   │       ├── CursorPagination.tsx
│   │       ├── SearchInput.tsx
│   │       ├── FilterDropdown.tsx
│   │       ├── StatusBadge.tsx
│   │       ├── DateDisplay.tsx
│   │       └── UserAvatar.tsx
│   │
│   ├── lib/
│   │   ├── api.ts               # API client with auth
│   │   ├── auth.ts              # Auth utilities
│   │   ├── constants.ts         # Status colors, labels, etc.
│   │   ├── utils.ts             # cn(), format helpers
│   │   └── validations.ts       # Shared Zod schemas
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
│       ├── index.ts             # All TypeScript types
│       ├── api.ts               # API response types
│       └── enums.ts             # All enum types
│
├── public/
│   ├── logo.svg
│   └── placeholder.png
└── .env.local
```

---

## 3. Environment Variables

```env
# .env.local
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

async function apiFetch<T>(
  path: string,
  options?: RequestInit
): Promise<T> {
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

// Token refresh interceptor
let isRefreshing = false;
let failedQueue: Array<{
  resolve: (token: string) => void;
  reject: (error: Error) => void;
}> = [];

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
```

```typescript
// src/types/index.ts
import {
  Role, UserStatus, CasePhase, TaskStatus,
  SubmissionStatus, SignatureType, OrientationStatus,
  ReimbursementStatus, NotificationStatus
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
  category: string;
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
  scanStatus: string;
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
  // Intern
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

  // HR
  activeCases?: number;
  docsAwaitingReview?: number;
  overdueItems?: number;
  orientationReady?: number;
  cases?: OnboardingCase[];

  // Service Desk / TRC
  queue?: Task[];

  // POC
  assignedInterns?: Array<{
    case: OnboardingCase;
    progress: { completed: number; total: number };
    blockers: number;
    orientation?: OrientationSession;
    pendingReimbursements: number;
  }>;

  // Admin (extends HR)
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
import { CasePhase, TaskStatus, SubmissionStatus, ReimbursementStatus } from '@/types/enums';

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

export const TASK_STATUS_COLORS: Record<TaskStatus, string> = {
  [TaskStatus.NOT_STARTED]: 'bg-gray-100 text-gray-700',
  [TaskStatus.IN_PROGRESS]: 'bg-blue-100 text-blue-700',
  [TaskStatus.COMPLETED]: 'bg-green-100 text-green-700',
  [TaskStatus.BLOCKED]: 'bg-yellow-100 text-yellow-700',
  [TaskStatus.WAIVED]: 'bg-purple-100 text-purple-700',
};

export const SUBMISSION_STATUS_COLORS: Record<SubmissionStatus, string> = {
  [SubmissionStatus.NOT_SUBMITTED]: 'bg-gray-100 text-gray-700',
  [SubmissionStatus.SUBMITTED]: 'bg-blue-100 text-blue-700',
  [SubmissionStatus.UNDER_REVIEW]: 'bg-yellow-100 text-yellow-700',
  [SubmissionStatus.APPROVED]: 'bg-green-100 text-green-700',
  [SubmissionStatus.REJECTED]: 'bg-red-100 text-red-700',
  [SubmissionStatus.CORRECTION_REQUESTED]: 'bg-orange-100 text-orange-700',
};

export const REIMBURSEMENT_STATUS_COLORS: Record<ReimbursementStatus, string> = {
  [ReimbursementStatus.SUBMITTED]: 'bg-blue-100 text-blue-700',
  [ReimbursementStatus.APPROVED]: 'bg-green-100 text-green-700',
  [ReimbursementStatus.REJECTED]: 'bg-red-100 text-red-700',
  [ReimbursementStatus.PAID]: 'bg-green-100 text-green-700',
};

export const SIGNATURE_TYPE_LABELS: Record<string, string> = {
  OFFER_ACKNOWLEDGEMENT: 'Offer Acknowledgement',
  POLICY_ACKNOWLEDGEMENT: 'Policy Acknowledgement',
  CONFIDENTIALITY_AGREEMENT: 'Confidentiality Agreement',
  BADGE_AND_EQUIPMENT_RECEIPT: 'Badge & Equipment Receipt',
};

export const NAV_ITEMS = [
  { label: 'Dashboard', href: '/dashboard', roles: ['INTERN', 'HR', 'SERVICE_DESK', 'TRC', 'POC', 'ADMIN'] },
  { label: 'My Onboarding', href: '/my-onboarding', roles: ['INTERN'] },
  { label: 'Cases', href: '/cases', roles: ['HR', 'ADMIN'] },
  { label: 'Queue', href: '/queue', roles: ['SERVICE_DESK', 'TRC'] },
  { label: 'My Interns', href: '/my-interns', roles: ['POC'] },
  { label: 'Orientation', href: '/orientation', roles: ['HR', 'ADMIN'] },
  { label: 'Admin', href: '/admin', roles: ['ADMIN'] },
];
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
  legalFirstName: z.string().min(1),
  legalMiddleName: z.string().optional(),
  legalLastName: z.string().min(1),
  preferredName: z.string().optional(),
  dateOfBirth: z.string().min(1),
  addressLine1: z.string().min(1),
  addressLine2: z.string().optional(),
  city: z.string().min(1),
  state: z.string().min(1),
  postalCode: z.string().min(1),
  personalEmail: z.string().email(),
  mobilePhone: z.string().min(1),
  tshirtSize: z.string().optional(),
  dietaryRestrictions: z.string().optional(),
});

export const emergencyContactSchema = z.object({
  fullName: z.string().min(1),
  relationship: z.string().min(1),
  primaryPhone: z.string().min(1),
  alternatePhone: z.string().optional(),
  email: z.string().email().optional(),
  addressLine1: z.string().optional(),
  city: z.string().optional(),
  state: z.string().optional(),
  postalCode: z.string().optional(),
});

export const breezeCardSchema = z.object({
  applicantFullName: z.string().min(1),
  homeAddressLine1: z.string().min(1),
  city: z.string().min(1),
  state: z.string().min(1),
  postalCode: z.string().min(1),
  phone: z.string().min(1),
  commuteMethod: z.string().min(1),
});

export const signatureSchema = z.object({
  signatureType: z.string().min(1),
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
  periodStart: z.string().min(1),
  periodEnd: z.string().min(1),
  amountCents: z.number().positive(),
  receiptFileId: z.string().uuid(),
  description: z.string().optional(),
});

export const orientationSessionSchema = z.object({
  title: z.string().min(1),
  sessionDate: z.string().min(1),
  startTime: z.string().min(1),
  endTime: z.string().min(1),
  location: z.string().min(1),
  capacity: z.number().positive(),
  facilitatorUserId: z.string().uuid(),
  notes: z.string().optional(),
});
```

---

## 8. Screen Specifications

### 8.1 Auth Pages

#### Login Page (`/login`)
- Centered card layout
- MARTA logo at top
- Email input
- Password input
- "Sign In" button (full width)
- "Forgot password?" link
- Error toast on failure

#### Activate Page (`/activate`)
- Centered card layout
- 8-character code input (auto-uppercase)
- New password input with strength indicator
- Confirm password input
- "Activate Account" button
- Success → redirect to login

#### Forgot Password Page (`/forgot-password`)
- Centered card layout
- Email input
- "Send Reset Link" button
- Success message: "Check your email"

---

### 8.2 App Shell

#### TopBar
- Left: MARTA logo + "Onboarding Portal"
- Center: Case number (when in case context)
- Right: Notification bell (with count badge) + User avatar dropdown
  - Profile
  - Logout

#### Sidebar (Desktop ≥ 768px)
- Fixed left, 256px wide
- Navigation items filtered by user role
- Active item highlighted
- Collapsible to icons only

#### BottomNav (Mobile < 768px)
- Fixed bottom
- 4-5 tab icons with labels
- Same items as sidebar

---

### 8.3 Intern Dashboard (`/dashboard` for INTERN)

**Layout:** Single column, stacked cards

1. **Progress Ring** (top center)
   - Circular progress: completed / total tasks
   - Percentage in center

2. **Phase Stepper** (horizontal)
   - Steps: Offer → Documents → Tech Prep → Orientation → Complete
   - Current step highlighted
   - Completed steps with checkmark

3. **"Needs Your Attention" Card**
   - List of open tasks + rejected documents
   - Sorted by due date
   - Overdue items in red with days-late badge
   - Each item links to detail

4. **Documents Card**
   - List of required documents
   - Per-item status chip (Submitted, Approved, etc.)
   - Upload button for not-yet-submitted

5. **Forms Card**
   - Personal Info: ✓ or incomplete
   - Emergency Contact: ✓ or incomplete
   - Breeze Card: ✓ or incomplete
   - Click to edit

6. **Orientation Card**
   - Date, time, location (once scheduled)
   - "Not yet scheduled" state

7. **POC Card**
   - POC name, email, title

---

### 8.4 HR Dashboard (`/dashboard` for HR)

**Layout:** Stats row + table

1. **Stats Row** (4 cards)
   - Active Cases (count)
   - Docs Awaiting Review (count, orange)
   - Overdue Items (count, red)
   - Ready for Orientation (count, green)

2. **Cases Table**
   - Columns: Intern, Department, Start Date, Phase, Docs, Tasks, Readiness, POC
   - Phase shown as colored badge
   - Readiness: green checkmark or amber warning with blocker count
   - Click row → case detail

3. **Documents to Review Queue** (sidebar or tab)
   - List of submissions with status `SUBMITTED` or `UNDER_REVIEW`
   - Click to review

---

### 8.5 Service Desk / TRC Dashboard (`/dashboard` for SERVICE_DESK/TRC)

**Layout:** Flat queue table

1. **Queue Table**
   - Columns: Intern, Task, Due Date, Status, Notes
   - Inline status change dropdown
   - Inline notes textarea
   - Overdue rows pinned to top with red highlight
   - Sort by due date

2. **Bulk Actions Bar** (appears on row selection)
   - "Mark In Progress" button
   - "Mark Complete" button
   - Selected count display

---

### 8.6 POC Dashboard (`/dashboard` for POC)

**Layout:** Card grid

1. **Intern Cards** (one per assigned intern)
   - Intern name + start date
   - Progress bar (completed / total tasks)
   - Blockers count (red badge if > 0)
   - Orientation date (if scheduled)
   - Workspace prep task status
   - Pending parking reimbursements (count, click to decide)

---

### 8.7 Admin Dashboard (`/dashboard` for ADMIN)

**Layout:** Extends HR dashboard + admin sections

1. Everything HR has
2. **Quick Links**
   - User Management
   - Task Templates
   - Document Requirements
   - Notification Templates
   - Notification Delivery Log

---

### 8.8 Case List (`/cases`)

**Layout:** Full-width table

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

### 8.9 Case Detail (`/cases/[id]`)

**Layout:** Header + tabbed content

#### Header
- Intern name, email, avatar
- Case number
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
- Document requirements list
- Per requirement: current submission status
- Upload button for new/resubmit
- For HR: Review button opens review dialog

**Forms Tab**
- Personal Info card → click to view/edit
- Emergency Contact card → click to view/edit (1-2 contacts)
- Breeze Card card → click to view/edit
- Each card shows completion status

**Signatures Tab**
- 4 signature cards (one per SignatureType)
- Each shows:
  - Type label
  - Captured by (name + timestamp)
  - Upload slot for scanned copy
  - If not signed: typed-name attestation input + "Sign" button

**Orientation Tab**
- Session info (date, time, location) if assigned
- Attendance status
- Day-of checklist (if HR/ADMIN and orientation day)

**Reimbursements Tab** (only if needsParking)
- Reimbursement list
- Submit new form
- Approve/reject actions (for POC/HR)

**Activity Tab**
- Audit log table
- Columns: Date, Actor, Action, Details
- Sorted newest first

---

### 8.10 My Onboarding (`/my-onboarding`)

**Layout:** Same as Intern Dashboard but dedicated page
- Progress ring
- Phase stepper
- Task list with status
- Document upload area
- Form cards
- Orientation info

---

### 8.11 Queue (`/queue`)

**Layout:** Same as Service Desk/TRC Dashboard
- Flat task queue table
- Inline editing
- Bulk actions

---

### 8.12 My Interns (`/my-interns`)

**Layout:** Same as POC Dashboard
- Card grid of assigned interns
- Progress, blockers, orientation, reimbursements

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
- Columns: Intern Name, Photo ✓/✗, Badge ✓/✗, Laptop ✓/✗, Credentials ✓/✗
- Toggle chips for each item
- Badge number input
- Laptop asset tag input
- "Complete" button (disabled with tooltip until all items done)

---

### 8.14 Admin Pages

#### Users (`/admin/users`)
- User table: Name, Email, Role, Status, Last Login
- Create User dialog
- Edit User dialog
- Resend Invite action

#### Task Templates (`/admin/templates`)
- Template table: Code, Title, Owner, Category, Anchor, Offset, Blocking
- Create/Edit template dialog

#### Document Requirements (`/admin/templates/documents`)
- Requirement table: Code, Name, Required, Due Anchor
- Create/Edit requirement dialog

#### Notification Templates (`/admin/notifications`)
- Template table: Type, Channel, Active
- Edit template dialog (subject + body with variable placeholders)

#### Notification Delivery Log (`/admin/notifications`)
- Log table: Type, Recipient, Status, Scheduled, Sent, Error
- Retry button for FAILED notifications

---

## 9. Component Specifications

### 9.1 ProgressRing

```tsx
// Props: completed: number, total: number, size?: number
// SVG circle with stroke-dasharray animation
// Center text: percentage
// Color: green if 100%, blue otherwise
```

### 9.2 PhaseStepper

```tsx
// Props: currentPhase: CasePhase
// Horizontal stepper with 5 steps
// Steps connected by lines
// Current: highlighted circle + label
// Completed: green checkmark
// Future: gray circle
// Responsive: stacks vertically on mobile
```

### 9.3 ReadinessBanner

```tsx
// Props: readiness: Readiness
// If ready: green background, checkmark icon, "Ready for Orientation"
// If not ready: amber background, warning icon, "Not Ready" + list of blockers
```

### 9.4 TaskStatusBadge

```tsx
// Props: status: TaskStatus
// Colored badge with label
// Uses TASK_STATUS_COLORS constant
```

### 9.5 DocumentUpload

```tsx
// Props: requirement: DocumentRequirement, caseId: string
// Drag-and-drop zone OR click to browse
// File type validation (client-side)
// File size validation (client-side)
// Upload progress bar
// On success: invalidate query, show success toast
```

### 9.6 ToggleChip (Day-of Console)

```tsx
// Props: label: string, checked: boolean, onChange: (checked: boolean) => void
// Pill-shaped toggle
// Green when checked, gray when unchecked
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
- Visible focus rings (ring-2 ring-offset-2)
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
- 401 → Redirect to login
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
            staleTime: 30_000,      // 30 seconds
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

Build screens in this order (each screen should be functional before moving on):

1. **Auth pages** (login, activate, forgot-password)
2. **App shell** (layout, sidebar, topbar, bottom nav)
3. **Intern dashboard + My Onboarding**
4. **Case list + Case detail** (HR/Admin)
5. **Task queue** (Service Desk/TRC)
6. **Document upload + review**
7. **Forms** (Personal Info, Emergency Contact, Breeze Card)
8. **POC dashboard** (My Interns)
9. **Orientation** (sessions, day-of console)
10. **Signatures**
11. **Reimbursements**
12. **Admin pages** (users, templates, notifications)
13. **Polish** (loading states, empty states, error handling, mobile)
