const API_BASE = "";  // Use proxy (next.config.ts rewrites /api/* → backend)

interface RequestOptions extends RequestInit {
  noAuth?: boolean;
  _retry?: boolean;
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
      try {
        const newToken = await this.doRefresh();
        if (newToken) {
          headers["Authorization"] = `Bearer ${newToken}`;
          const retryResponse = await fetch(`${this.baseUrl}${endpoint}`, {
            ...fetchOptions,
            headers,
          });
          if (!retryResponse.ok) {
            const error = await retryResponse.json().catch(() => ({ message: "Request failed" }));
            throw new Error(error.message || `HTTP ${retryResponse.status}`);
          }
          if (retryResponse.status === 204) return undefined as T;
          return retryResponse.json();
        }
      } catch {
        // Refresh failed — clear tokens and redirect to login
        this.clearTokens();
        if (typeof window !== "undefined" && window.location.pathname !== "/") {
              window.location.href = "/";
        }
        throw new Error("Session expired");
      }
    }

    if (!response.ok) {
      const error = await response.json().catch(() => ({ message: "Request failed" }));
      throw new Error(error.message || `HTTP ${response.status}`);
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

export function getUser(): User | null {
  if (typeof window === "undefined") return null;
  const data = localStorage.getItem("user");
  return data ? JSON.parse(data) : null;
}

// Types
export interface User {
  id: string;
  email: string;
  name: string;
  martaId?: string;
  role: string;
  active: boolean;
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
  priority: string;
  internId: string;
  internName: string;
  cohortId: string;
  cohortName: string;
  isTemplate: boolean;
  dueDate?: string;
  offerAcceptedAt?: string;
  completedAt?: string;
  createdAt: string;
  totalTasks: number;
  completedTasks: number;
  totalDocuments: number;
  receivedDocuments: number;
  totalSignatures: number;
  signedSignatures: number;
  allDocumentsReceived: boolean;
  allTasksCompleted: boolean;
}

export interface TaskResponse {
  id: string;
  caseId: string;
  caseNumber?: string;
  internName?: string;
  title: string;
  description?: string;
  status: string;
  dueDate?: string;
  completedAt?: string;
  createdAt: string;
}

export interface DocumentResponse {
  id: string;
  caseId: string;
  type: string;
  label: string;
  direction: string;
  storageKey?: string;
  mimeType?: string;
  fileSize?: number;
  required: boolean;
  received: boolean;
  approved: boolean;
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

export interface DashboardResponse {
  type: string;
  [key: string]: unknown;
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
