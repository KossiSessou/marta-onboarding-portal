const API_BASE = "";  // Use proxy (next.config.ts rewrites /api/* → backend)

interface RequestOptions extends RequestInit {
  noAuth?: boolean;
  _retry?: boolean;
}

/**
 * A failed request, with everything the server told us.
 *
 * Errors used to be flattened to `new Error(body.message)`, discarding the status, the machine
 * readable `code`, the per-field `fieldErrors`, and the `requestId`. That is why a validation
 * failure could only ever render as "Some fields need attention." with no way to say *which* field —
 * the information arrived and was thrown away one layer below the form.
 */
export class ApiError extends Error {
  readonly status: number;
  readonly code?: string;
  /** Field name → message, from the server's bean validation. */
  readonly fieldErrors?: Record<string, string>;
  readonly requestId?: string;

  constructor(status: number, body: Record<string, unknown>) {
    super(
      typeof body.message === "string" && body.message
        ? body.message
        : `Request failed (${status})`
    );
    this.name = "ApiError";
    this.status = status;
    this.code = typeof body.code === "string" ? body.code : undefined;
    this.fieldErrors = (body.fieldErrors as Record<string, string>) ?? undefined;
    this.requestId = typeof body.requestId === "string" ? body.requestId : undefined;
  }
}

async function toApiError(response: Response): Promise<ApiError> {
  const body = await response.json().catch(() => ({}));
  return new ApiError(response.status, body as Record<string, unknown>);
}

/** Per-field messages if this was a validation failure, otherwise nothing. */
export function fieldErrorsOf(e: unknown): Record<string, string> {
  return e instanceof ApiError && e.fieldErrors ? e.fieldErrors : {};
}

class ApiClient {
  private baseUrl: string;
  private refreshPromise: Promise<string> | null = null;

  constructor(baseUrl: string) {
    this.baseUrl = baseUrl;
  }

  private getToken(): string | null {
    if (typeof window === "undefined") return null;
    return localStorage.getItem("accessToken");
  }

  private getRefreshToken(): string | null {
    if (typeof window === "undefined") return null;
    return localStorage.getItem("refreshToken");
  }

  async request<T>(endpoint: string, options: RequestOptions = {}): Promise<T> {
    const { noAuth = false, _retry = false, ...fetchOptions } = options;
    const headers: Record<string, string> = {
      "Content-Type": "application/json",
      ...(fetchOptions.headers as Record<string, string>),
    };

    if (!noAuth) {
      const token = this.getToken();
      if (token) {
        headers["Authorization"] = `Bearer ${token}`;
      }
    }

    const response = await fetch(`${this.baseUrl}${endpoint}`, {
      ...fetchOptions,
      headers,
    });

    // If 401 and we haven't retried, attempt token refresh
    if (response.status === 401 && !_retry && !noAuth) {
      const newToken = await this.doRefresh();

      // No refresh token, or the refresh itself was rejected. The session is over —
      // clear it and send the user to login rather than surfacing a bare error string.
      if (!newToken) {
        this.endSession();
        throw new Error("Session expired");
      }

      headers["Authorization"] = `Bearer ${newToken}`;
      const retryResponse = await fetch(`${this.baseUrl}${endpoint}`, {
        ...fetchOptions,
        headers,
      });

      // Still unauthenticated after a successful refresh means the session is genuinely done.
      if (retryResponse.status === 401) {
        this.endSession();
        throw new Error("Session expired");
      }
      if (!retryResponse.ok) {
        throw await toApiError(retryResponse);
      }
      if (retryResponse.status === 204) return undefined as T;
      return retryResponse.json();
    }

    if (!response.ok) {
      throw await toApiError(response);
    }

    if (response.status === 204) return undefined as T;
    return response.json();
  }

  /** Refresh the access token using the refresh token. De-duplicates concurrent refreshes. */
  private async doRefresh(): Promise<string | null> {
    const refreshToken = this.getRefreshToken();
    if (!refreshToken) return null;

    // De-duplicate concurrent refresh calls
    if (this.refreshPromise) return this.refreshPromise;

    this.refreshPromise = (async () => {
      try {
        const response = await fetch(`${this.baseUrl}/api/auth/refresh`, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            "Authorization": `Bearer ${refreshToken}`,
          },
        });

        if (!response.ok) {
          this.clearTokens();
          return null;
        }

        const data = await response.json();
        this.setTokens(data.accessToken, data.refreshToken);
        return data.accessToken;
      } catch {
        this.clearTokens();
        return null;
      } finally {
        this.refreshPromise = null;
      }
    })();

    return this.refreshPromise;
  }

  private setTokens(accessToken: string, refreshToken: string) {
    localStorage.setItem("accessToken", accessToken);
    localStorage.setItem("refreshToken", refreshToken);
  }

  private clearTokens() {
    localStorage.removeItem("accessToken");
    localStorage.removeItem("refreshToken");
    localStorage.removeItem("user");
  }

  /** Drop local session state and bounce to login, unless we are already there. */
  private endSession() {
    this.clearTokens();
    if (typeof window !== "undefined" && window.location.pathname !== "/") {
      window.location.href = "/";
    }
  }

  get<T>(endpoint: string, options?: RequestOptions) {
    return this.request<T>(endpoint, { method: "GET", ...options });
  }

  post<T>(endpoint: string, body?: unknown, options?: RequestOptions) {
    return this.request<T>(endpoint, {
      method: "POST",
      body: body ? JSON.stringify(body) : undefined,
      ...options,
    });
  }

  patch<T>(endpoint: string, body?: unknown, options?: RequestOptions) {
    return this.request<T>(endpoint, {
      method: "PATCH",
      body: body ? JSON.stringify(body) : undefined,
      ...options,
    });
  }

  delete<T>(endpoint: string, options?: RequestOptions) {
    return this.request<T>(endpoint, { method: "DELETE", ...options });
  }

  /**
   * Multipart upload. Deliberately does not set Content-Type — the browser must supply it with
   * the multipart boundary, and the JSON default in `request` would corrupt the body.
   */
  async upload<T>(endpoint: string, file: File): Promise<T> {
    const body = new FormData();
    body.append("file", file);

    const headers: Record<string, string> = {};
    const token = this.getToken();
    if (token) headers["Authorization"] = `Bearer ${token}`;

    const response = await fetch(`${this.baseUrl}${endpoint}`, { method: "POST", headers, body });
    if (!response.ok) {
      throw await toApiError(response);
    }
    return response.json();
  }

  /**
   * Fetch a protected file and hand it to the browser as a download.
   *
   * Goes through fetch rather than a plain link because the endpoint needs the bearer token,
   * and §7 forbids exposing direct storage URLs.
   */
  /** Fetch a protected file as a Blob so it can be previewed inside the site. */
  async fileBlob(endpoint: string): Promise<Blob> {
    const headers: Record<string, string> = {};
    const token = this.getToken();
    if (token) headers["Authorization"] = `Bearer ${token}`;

    const response = await fetch(`${this.baseUrl}${endpoint}`, { headers });
    if (!response.ok) {
      throw await toApiError(response);
    }
    return response.blob();
  }

  async download(endpoint: string, fallbackName: string): Promise<void> {
    const headers: Record<string, string> = {};
    const token = this.getToken();
    if (token) headers["Authorization"] = `Bearer ${token}`;

    const response = await fetch(`${this.baseUrl}${endpoint}`, { headers });
    if (!response.ok) {
      throw await toApiError(response);
    }

    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    try {
      const link = document.createElement("a");
      link.href = url;
      link.download = filenameFromDisposition(response.headers.get("Content-Disposition"), fallbackName);
      document.body.appendChild(link);
      link.click();
      link.remove();
    } finally {
      URL.revokeObjectURL(url);
    }
  }
}

function filenameFromDisposition(header: string | null, fallback: string): string {
  if (!header) return fallback;
  const utf8 = /filename\*=UTF-8''([^;]+)/i.exec(header);
  if (utf8) return decodeURIComponent(utf8[1]);
  const plain = /filename="?([^";]+)"?/i.exec(header);
  return plain ? plain[1] : fallback;
}

export const api = new ApiClient(API_BASE);

// Auth helpers
export function setTokens(accessToken: string, refreshToken: string) {
  localStorage.setItem("accessToken", accessToken);
  localStorage.setItem("refreshToken", refreshToken);
}

export function getToken(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem("accessToken");
}

export function clearTokens() {
  localStorage.removeItem("accessToken");
  localStorage.removeItem("refreshToken");
  localStorage.removeItem("user");
}

export function setUser(user: User) {
  localStorage.setItem("user", JSON.stringify(user));
}

/**
 * Map the server's identity payload onto the client User shape.
 *
 * `active` is hardcoded because /api/auth/me does not report it — the server has no
 * INVITED/ACTIVE state yet, only a boolean plus a null-password sentinel. Revisit when
 * user_status lands.
 */
export function toUser(res: AuthResponse): User {
  return {
    id: res.userId,
    email: res.email,
    name: res.name,
    role: res.role,
    active: true,
    capabilities: res.capabilities,
  };
}

/** Pull a displayable message off an unknown thrown value. */
export function errorMessage(e: unknown, fallback = "Something went wrong"): string {
  return e instanceof Error && e.message ? e.message : fallback;
}

export function getUser(): User | null {
  if (typeof window === "undefined") return null;
  const data = localStorage.getItem("user");
  return data ? JSON.parse(data) : null;
}

// Types
export type UserStatus = "INVITED" | "ACTIVE" | "DISABLED";

export interface User {
  id: string;
  email: string;
  name: string;
  martaId?: string;
  role: string;
  active: boolean;
  /** §7.1 lifecycle. Prefer this over `active`, which it supersedes. */
  userStatus?: UserStatus;
  capabilities?: string[];
}

export interface AuthResponse {
  accessToken?: string;
  refreshToken?: string;
  tokenType?: string;
  email: string;
  name: string;
  role: string;
  userId: string;
  capabilities?: string[];
}

export interface CaseResponse {
  id: string;
  caseNumber: string;
  title: string;
  description?: string;
  status: string;
  internId: string;
  internName: string;
  /** Optional — cohorts are deferred (spec §8). */
  cohortId?: string;
  cohortName?: string;
  isTemplate: boolean;

  // §1 Stage 1 — what HR records on acceptance
  school?: string;
  department?: string;
  /** Date-only ("YYYY-MM-DD"). Never pass to `new Date()` — see formatLocalDate. */
  internshipStartDate: string;
  internshipEndDate?: string;
  pocUserId?: string;
  pocName?: string;
  pocEmail?: string;

  dueDate?: string;
  offerAcceptedAt?: string;
  completedAt?: string;
  createdAt: string;
  /** §10 #6: named blockers. Prefer this over the counters below. */
  readiness?: Readiness;
  totalTasks: number;
  completedTasks: number;
  totalDocuments: number;
  /** BR-07 counts approvals, not uploads — an uploaded-but-unreviewed document is not done. */
  approvedDocuments: number;
  totalSignatures: number;
  signedSignatures: number;
  allDocumentsApproved: boolean;
  allTasksCompleted: boolean;
}

export type OwnerRole = "INTERN" | "HR" | "SERVICE_DESK" | "POC" | "ADMIN";

export type BlockerKind =
  | "SETUP_STEP"
  | "DOCUMENT"
  | "FORM"
  | "SIGNATURE"
  | "VIDEO"
  | "ONBOARDING_DATE";

/** One named reason a case is not ready (BR-07). */
export interface Blocker {
  code: string;
  label: string;
  kind: BlockerKind;
  owner: OwnerRole;
  dueDate?: string;
  overdue: boolean;
}

/**
 * §10 #6: "When a case is not ready, the UI names the specific blockers rather than showing a
 * percentage." Render `blockers`; `percentComplete` is only a coarse bar hint.
 */
export interface Readiness {
  ready: boolean;
  percentComplete: number;
  blockers: Blocker[];
}

export interface StepProgress {
  id: string;
  code?: string;
  title: string;
  ownerRole: OwnerRole;
  status: string;
  blocking: boolean;
  waived: boolean;
  dueDate?: string;
  overdue: boolean;
  notes?: string;
}

/** The PII-free view behind CASE_VIEW_PROGRESS (§3.1). */
export interface CaseProgressResponse {
  id: string;
  caseNumber: string;
  internName: string;
  department?: string;
  status: string;
  internshipStartDate: string;
  internshipEndDate?: string;
  pocName?: string;
  onboardingDate?: string;
  onboardingLocation?: string;
  readiness: Readiness;
  steps: StepProgress[];
}

export interface TaskResponse {
  id: string;
  caseId: string;
  caseNumber?: string;
  internName?: string;
  /** Stable step identity, e.g. IT_REQUEST_LAPTOP. Null for ad-hoc tasks. */
  code?: string;
  title: string;
  description?: string;
  /** Who owns this step — answers "who is holding it up?" (spec §10 #5). */
  ownerRole: OwnerRole;
  status: string;
  blocking: boolean;
  waived: boolean;
  waivedReason?: string;
  notes?: string;
  dueDate?: string;
  completedAt?: string;
  createdAt: string;
}

export type DocumentStatus =
  | "PENDING_UPLOAD"
  | "UNDER_REVIEW"
  | "APPROVED"
  | "REJECTED"
  | "CORRECTION_REQUESTED";

export interface DocumentResponse {
  id: string;
  caseId: string;
  caseNumber?: string;
  internName?: string;
  type: string;
  label: string;
  direction: string;
  status: DocumentStatus;
  version: number;
  /** The storage key is never exposed — downloads go through the authorized endpoint. */
  hasFile: boolean;
  mimeType?: string;
  fileSize?: number;
  originalFilename?: string;
  required: boolean;
  reviewComment?: string;
  reviewedByName?: string;
  reviewedAt?: string;
  notes?: string;
  createdAt: string;
}

export interface NotificationResponse {
  id: string;
  title: string;
  message?: string;
  category: string;
  channel: string;
  read: boolean;
  recipientId: string;
  entityType?: string;
  entityId?: string;
  createdAt: string;
}

export interface SignatureResponse {
  id: string;
  caseId: string;
  signatureType: string;
  signerName?: string;
  signed: boolean;
  signedAt?: string;
  typedName?: string;
  documentUrl?: string;
}

export interface OrientationResponse {
  id: string;
  internId: string;
  internName: string;
  cohortId: string;
  cohortName: string;
  status: string;
  orientationDate?: string;
  photoTaken: boolean;
  badgeIssued: boolean;
  laptopIssued: boolean;
  credentialsProvisioned: boolean;
  completedAt?: string;
}

export interface ReimbursementResponse {
  id: string;
  caseId: string;
  internId: string;
  status: string;
  amount: number;
  description?: string;
  receiptStorageKey?: string;
  reviewedBy?: string;
  reviewedAt?: string;
  createdAt: string;
}

export interface OnboardingDateOptionResponse {
  id: string;
  sessionDate: string;
  startTime: string;
  endTime: string;
  location: string;
  capacity: number;
  selectedCount: number;
  isPublished: boolean;
  published: boolean;
  createdAt: string;
}

export interface OnboardingDateSelectionResponse {
  id: string;
  caseId: string;
  optionId: string;
  sessionDate: string;
  startTime: string;
  endTime: string;
  location: string;
  selectedAt: string;
  selectedByName: string;
}

export interface OnboardingVideoResponse {
  id: string;
  code: string;
  title: string;
  description?: string;
  url: string;
  durationSeconds?: number;
  isRequired: boolean;
  required: boolean;
  sortOrder: number;
  isWatched: boolean;
  watched: boolean;
  completedAt?: string;
  lastPositionSeconds: number;
}

export interface InternDashboard {
  type: "INTERN";
  internName?: string;
  caseNumber?: string;
  internshipStartDate: string;
  onboardingDate?: string;
  readiness?: Readiness;
  unreadNotifications: number;
}

export interface HrDashboard {
  type: "HR";
  activeCases: number;
  documentsAwaitingReview: number;
  overdueItems: number;
  readyForOrientation: number;
  recentCases: {
    id: string;
    caseNumber: string;
    internName: string;
    department?: string;
    internshipStartDate: string;
    status: string;
    outstandingBlockers: number;
    ready: boolean;
  }[];
}

export interface ServiceDeskDashboard {
  type: "SERVICE_DESK";
  openSteps: number;
  overdueSteps: number;
  dueThisWeek: number;
}

export interface PocDashboard {
  type: "POC";
  assignedInterns: number;
  internsWithBlockers: number;
  interns: {
    caseId: string;
    name: string;
    internshipStartDate: string;
    onboardingDate?: string;
    percentComplete: number;
    outstandingBlockers: number;
    ready: boolean;
  }[];
}

export interface AdminDashboard {
  type: "ADMIN";
  totalUsers: number;
  totalInterns: number;
  invitedUsers: number;
  activeCases: number;
  notificationsPending: number;
  notificationsFailed: number;
}

/**
 * Discriminated union on `type`, supplied by the server.
 *
 * This replaces `{ type: string; [key: string]: unknown }`, which forced every consumer to cast
 * through `any` — the source of 10 of the project's lint errors — and to sniff for fields rather
 * than switch on a tag.
 */
export type DashboardResponse =
  | InternDashboard
  | HrDashboard
  | ServiceDeskDashboard
  | PocDashboard
  | AdminDashboard;

/** What HR records at §1 Stage 1, when a signed offer comes back by email. */
export interface CreateCaseRequest {
  title: string;
  description?: string;
  internId: string;
  cohortId?: string;
  school?: string;
  department?: string;
  /** Date-only "YYYY-MM-DD". The anchor for every derived deadline (BR-03). */
  internshipStartDate: string;
  internshipEndDate?: string;
  pocUserId?: string;
  /** BR-01: a case exists only after HR records offer acceptance. */
  offerAcceptedAt: string;
}

export type NotificationStatus = "PENDING" | "SENT" | "FAILED" | "SUPPRESSED";

/** §4 Admin delivery log. Only possible since notifications gained a status column. */
export interface DeliveryLogResponse {
  id: string;
  recipientEmail: string;
  recipientName?: string;
  category: string;
  channel: string;
  status: NotificationStatus;
  title: string;
  attemptCount: number;
  createdAt: string;
  sentAt?: string;
  nextAttemptAt?: string;
  lastError?: string;
}

/** BR-11: one append-only row per state change. */
export interface AuditLogResponse {
  id: string;
  occurredAt: string;
  actorEmail?: string;
  actorRole?: string;
  action: string;
  entityType: string;
  entityId?: string;
  caseId?: string;
  summary: string;
  details?: Record<string, unknown>;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
