# fix.md — Remediation Plan

Audit of `backend/` and `frontend-app/` as of 2026-07-26, against
`technology-intern-onboarding-portal-spec.md` §3.2 (the authoritative permission matrix).

The prompt for this audit was permissions. That is Part 1 and it is the largest section.
Part 2 covers everything else I found that blocks the project from working at all —
including one issue (Tailwind) that is arguably more urgent than the permission bugs,
because it means the UI currently renders unstyled.

---

## 0. Findings at a glance

| # | Finding | Severity | Area |
|---|---|:--:|---|
| F1 | Frontend role comes from `localStorage` and is user-editable — anyone can unlock Admin nav | **Critical** | Permissions |
| F2 | No authorization on `GET/PATCH /api/cases/{id}` — any intern can read/modify any case | **Critical** | Permissions |
| F3 | No ownership checks anywhere — `Policy` is role-only, never resource-aware | **Critical** | Permissions |
| F4 | `isManagement()` conflates HR + SERVICE_DESK + TRC + ADMIN, granting Service Desk rights the spec denies | **Critical** | Permissions |
| F5 | Tailwind v3 directives with Tailwind v4 installed — nearly all utilities silently drop; app renders unstyled | **Critical** | Build |
| F6 | No page-level route guards; `/cases`, `/orientation`, `/admin` reachable by URL for any role | High | Permissions |
| F7 | Queue and Orientation pages call endpoints that do not exist — both are non-functional | High | Correctness |
| F8 | Dashboard never calls `/api/dashboard`; the role-shaped dashboards are unused dead backend code | High | Correctness |
| F9 | No `GET /api/auth/me` (required by spec line 642) — no server-authoritative identity | High | Permissions |
| F10 | Access token expires in 15 min with no refresh wired up — sessions hard-fail | High | Auth |
| F11 | POC cannot approve reimbursements, though spec grants it | Medium | Permissions |
| F12 | Zero tests, backend and frontend, on a permission-critical system | Medium | Quality |
| F13 | `progress.md` materially misdescribes the current state | Medium | Docs |
| F14 | JWT secret defaults to a hardcoded literal | Medium | Security |

---

# PART 1 — PERMISSIONS

## 1.1 Root cause

The spec is unambiguous (§3.2):

> **Enforcement rule:** permissions are checked in a single server-side
> `authorize(user, action, resource)` policy module. Route handlers call it;
> UI only hides what the policy would deny.

Three things are missing against that sentence:

1. **`resource` is missing.** `policy/Policy.java` only answers *"what role is this?"*
   It has no method that takes a case, task, or document and asks whether *this* user
   may touch *that* record. So every check is role-only. `INTERN` passes or fails as a
   class; there is nothing that says "this intern, this case."

2. **Route handlers frequently don't call it.** `Policy` is injected into 10 controllers
   but a significant number of mutating and reading endpoints never invoke it.

3. **"UI only hides what the policy would deny" is inverted.** The UI currently hides
   based on a role string it reads out of `localStorage`, which the user controls, and
   the backend does not re-check. The UI is not reflecting the policy — it *is* the policy,
   for several screens.

The fix is to build the missing layer, not to patch individual endpoints. Patching
endpoints one at a time is how the current inconsistency happened.

---

## 1.2 The matrix vs. what the code actually does

Spec legend: `O` = own case only · `A` = assigned records only · `✓` = all · `—` = none.

| Capability | INTERN | HR | SVC_DESK | TRC | POC | ADMIN | Code today |
|---|:--:|:--:|:--:|:--:|:--:|:--:|---|
| View case detail | O | ✓ | A | A | A | ✓ | **Anyone, any case** — no check |
| Create onboarding case | — | ✓ | — | — | — | ✓ | `requireManagement()` → **SVC_DESK + TRC also pass** |
| Edit dates / POC | — | ✓ | — | — | — | ✓ | **No check at all** on `PATCH /api/cases/{id}` |
| Upload school documents | O | ✓ | — | — | — | ✓ | **No check** on `POST /documents/{id}/upload` |
| Review / approve documents | — | ✓ | — | — | — | ✓ | `requireManagement()` → **SVC_DESK + TRC also pass** |
| Update Service Desk tasks | — | ✓ | A | — | — | ✓ | **No check** on `PATCH .../tasks/{id}`; no A-scoping |
| Update TRC tasks | — | ✓ | — | A | — | ✓ | same — **no check** |
| Update POC tasks | — | ✓ | — | — | A | ✓ | same — **no check** |
| Schedule orientation | — | ✓ | — | — | — | ✓ | HR/ADMIN ✓ correct |
| Record day-of orientation | — | ✓ | — | — | — | ✓ | HR/ADMIN ✓ correct |
| Submit parking reimbursement | O | — | — | — | — | ✓ | `requireIntern()` — **ADMIN is wrongly excluded**, and no O-scoping |
| Approve parking reimbursement | — | ✓ | — | — | A | ✓ | HR/ADMIN only — **POC wrongly excluded** (F11) |
| Manage users & templates | — | — | — | — | — | ✓ | ADMIN ✓ correct |

### The `isManagement()` problem (F4)

```java
public boolean isManagement() {
    return isHr() || isServiceDesk() || isTrc() || isAdmin();
}
```

This single predicate gates case creation, document approval, document deletion, form
creation/deletion, and task creation/deletion. The spec gives Service Desk and TRC **none**
of those rights — they work a task queue and nothing else. Every `requireManagement()` call
site is therefore over-permissive by two roles.

`isManagement()` should be deleted, not fixed. It is a category that does not exist in the
spec. Replace each call site with the explicit capability it actually needs.

### The ownership problem (F2, F3)

These endpoints have **no** authorization call whatsoever. Every one is an IDOR: any
authenticated user, including an intern, can pass any UUID and get or change the record.

| Endpoint | Consequence |
|---|---|
| `GET /api/cases/{id}` | Intern reads any other intern's case |
| `PATCH /api/cases/{id}` | Intern edits any case — dates, status, priority |
| `GET /api/cases/{caseId}/tasks`, `/{id}` | Intern reads another intern's tasks |
| `PATCH /api/cases/{caseId}/tasks/{id}` | **Intern marks their own onboarding tasks complete** |
| `GET /api/cases/{caseId}/documents`, `/{id}` | Intern reads another intern's documents |
| `POST /api/cases/{caseId}/documents/{id}/upload` | Anyone uploads a file against any document |
| `GET /api/cases/{caseId}/forms`, `/{id}` | Reads any form, incl. Personal Info / Emergency Contact |
| `PATCH /api/cases/{caseId}/forms/{id}` | Anyone edits any form |
| `GET /api/cases/{caseId}/signatures`, `/{id}` | Reads any signature record |
| `POST .../signatures/{id}/sign` | `requireIntern()` only — **any intern signs any other intern's document** |
| `GET /api/orientation/intern/{internId}/cohort/{cohortId}` | Reads any intern's orientation record |
| `GET /api/interns/{internId}/reimbursements` | Reads any intern's financial records |
| `GET /api/cases/{caseId}/reimbursements` | Same, by case |
| `PATCH /api/notifications/{id}/read` | Marks another user's notification read |

Two of these deserve singling out. `PATCH .../tasks/{id}` with no check means the entire
onboarding workflow is self-attestable by the intern — they can mark "laptop issued" and
"credentials provisioned" themselves. And `POST .../signatures/{id}/sign` guarded only by
`requireIntern()` means intern A can legally sign intern B's documents. That is the most
serious single line in the codebase.

Also note `GET /api/cases/{caseId}/tasks/overdue` and `/upcoming` ignore `caseId` entirely
and call `taskRepository.findOverdueTasks(...)` globally. They are case-scoped URLs that
return the whole system's tasks, to any caller.

---

## 1.3 Backend fix — build the real policy module

### Step 1: define capabilities as an enum, mirroring §3.2 row-for-row

```java
package com.marta.onboarding.policy;

public enum Action {
    CASE_VIEW, CASE_CREATE, CASE_EDIT, CASE_COMPLETE,
    DOCUMENT_UPLOAD, DOCUMENT_REVIEW, DOCUMENT_DELETE,
    FORM_SUBMIT, FORM_VIEW,
    TASK_VIEW, TASK_CREATE, TASK_UPDATE, TASK_DELETE,
    SIGNATURE_CAPTURE_HR, SIGNATURE_SIGN_AS_INTERN,
    ORIENTATION_SCHEDULE, ORIENTATION_RECORD,
    REIMBURSEMENT_SUBMIT, REIMBURSEMENT_APPROVE,
    USER_MANAGE, AUDIT_VIEW
}
```

Naming the actions after spec rows is deliberate: it makes the matrix and the code
diff-able by a reviewer, and it makes the tests in §1.6 writable directly from the table.

### Step 2: one authorize entry point, resource-aware

```java
@Component
@RequiredArgsConstructor
public class Authorizer {

    private final CaseRepository caseRepository;
    private final CaseAssignmentRepository assignmentRepository;

    /** Throws UnauthorizedException if the current user may not perform action on resource. */
    public void require(Action action, UUID caseId) {
        if (!can(action, caseId)) {
            throw new UnauthorizedException("Not permitted: " + action);
        }
    }

    public boolean can(Action action, UUID caseId) {
        UserDetailsImpl me = currentUser();
        Role role = me.getRole();

        if (role == Role.ADMIN) return true;   // spec: superset of HR

        return switch (action) {
            case CASE_CREATE, CASE_EDIT, CASE_COMPLETE,
                 DOCUMENT_REVIEW, DOCUMENT_DELETE,
                 ORIENTATION_SCHEDULE, ORIENTATION_RECORD,
                 SIGNATURE_CAPTURE_HR      -> role == Role.HR;

            case CASE_VIEW, TASK_VIEW, FORM_VIEW -> switch (role) {
                case HR      -> true;
                case INTERN  -> ownsCase(me.getId(), caseId);
                case SERVICE_DESK, TRC, POC -> isAssignedTo(me.getId(), caseId);
                default      -> false;
            };

            case TASK_UPDATE -> role == Role.HR || isAssignedTo(me.getId(), caseId);

            case DOCUMENT_UPLOAD, FORM_SUBMIT,
                 SIGNATURE_SIGN_AS_INTERN,
                 REIMBURSEMENT_SUBMIT      -> role == Role.INTERN && ownsCase(me.getId(), caseId);

            case REIMBURSEMENT_APPROVE     -> role == Role.HR
                                              || (role == Role.POC && isAssignedTo(me.getId(), caseId));

            case USER_MANAGE, AUDIT_VIEW   -> false;   // ADMIN already returned true
            default                        -> false;
        };
    }

    private boolean ownsCase(UUID userId, UUID caseId) {
        return caseRepository.findById(caseId)
            .map(c -> c.getIntern().getId().equals(userId))
            .orElse(false);
    }

    private boolean isAssignedTo(UUID userId, UUID caseId) {
        return assignmentRepository.existsByCaseEntityIdAndUserId(caseId, userId);
    }
}
```

Note `AUDIT_VIEW` is listed as HR-or-Admin in the spec; adjust that arm once an audit log
exists — there is no audit entity in the code today (see §2.6).

### Step 3: resolve `caseId` for child resources

Most violations are on child routes (`/tasks/{id}`, `/documents/{id}`) where the caller
supplies a child UUID. Authorize against the child's **parent case**, loaded from the DB —
never against the `{caseId}` path segment, which the caller also controls and which today
is not verified to match the child at all. A caller can currently pass
`/api/cases/<their-own-case>/tasks/<someone-elses-task>` and the service ignores `caseId`
entirely.

Add to each service, or a small helper:

```java
UUID caseIdOf(UUID taskId) {
    return taskRepository.findById(taskId)
        .map(t -> t.getCaseEntity().getId())
        .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
}
```

And enforce the parent/child relationship so the path is coherent:

```java
if (!caseIdOf(taskId).equals(pathCaseId)) {
    throw new ResourceNotFoundException("Task", "id", taskId);
}
```

Return `404`, not `403`, when a user asks for a record they may not see. `403` confirms the
record exists, which leaks case numbers and intern identities to anyone who can enumerate UUIDs.

### Step 4: make list endpoints filter, not just gate

Gating a list endpoint is not enough — the query itself must be scoped. `CaseController.list`
does this correctly already and is the model to copy. `DocumentService.listByCase`,
`TaskService.listByCase`, `FormService.listByCase`, and `SignatureService.listByCase` all
return everything for a case with no filter.

Two things to add there:

- **Scope by caller.** Once `CASE_VIEW` passes, the caller is entitled to the case, so a
  full child list is acceptable — *except* for the document-visibility rule below.
- **Implement the intern document-visibility rule.** `progress.md` states "Documents 17–21
  are POC/Service Desk only (not intern-visible)," and nothing in `DocumentService`
  implements it. Add a `visible_to_intern` boolean to the `documents` table via a new
  Flyway migration (`V3__document_visibility.sql`), default it from the seed's document
  ordering, and filter in `listByCase` when `policy.isIntern()`.

### Step 5: fix the global-leak endpoints

`GET /api/cases/{caseId}/tasks/overdue` and `/upcoming` should either:

- be scoped to the case they are nested under (`findOverdueByCase(caseId)`), or
- be moved to top-level `/api/tasks/overdue` and `/api/tasks/upcoming`, filtered to the
  caller's assignments.

The Queue page wants the second one (see F7 in §2.2) — it already calls
`/api/tasks/upcoming`. Moving these routes fixes the leak and the broken page together,
which is why I'd take that option.

---

## 1.4 Frontend fix — stop trusting the client

### F1: role is currently user-editable

`auth-context.tsx` builds the user object from the login response and stores it in
`localStorage`; `getUser()` reads it back with `JSON.parse` on every page load. `Sidebar.tsx`
then filters nav on `user.role`. So:

```js
// in devtools, as an intern:
const u = JSON.parse(localStorage.getItem("user")); u.role = "ADMIN";
localStorage.setItem("user", JSON.stringify(u));
```

…reveals the full Admin nav after a refresh. Today the damage is mostly cosmetic *because*
several backend endpoints do check `ADMIN` — but it is cosmetic by luck, and given §1.2 the
same trick against `/cases` yields real unauthorized data.

**Fix:** add `GET /api/auth/me` on the backend (the spec requires it at line 642 and it is
simply missing), and have `AuthProvider` derive the user from it on mount instead of from
`localStorage`:

```tsx
useEffect(() => {
  if (!getToken()) { setLoading(false); return; }
  api.get<User>("/api/auth/me")
    .then(setUserState)
    .catch(() => clearToken())
    .finally(() => setLoading(false));
}, []);
```

Keep `localStorage` for the *token* only. Cache the user object if you want a faster first
paint, but treat the cache as a hint and let `/auth/me` overwrite it. The role must always
arrive from a signed source.

### F6: no route guards

`AppLayout` checks *authentication* and nothing else. There is no per-route role check, so
an intern navigating directly to `/cases`, `/orientation`, or `/admin` gets the page shell
and whatever the API returns. Combined with §1.2, `/cases` returns real data.

Add a guard component:

```tsx
// src/components/RequireRole.tsx
"use client";
export default function RequireRole({ roles, children }: { roles: string[]; children: React.ReactNode }) {
  const { user, loading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (!loading && user && !roles.includes(user.role)) router.replace("/dashboard");
  }, [user, loading, roles, router]);

  if (loading || !user || !roles.includes(user.role)) return null;
  return <>{children}</>;
}
```

Wrap each restricted page. Prefer a `layout.tsx` per route group so the guard cannot be
forgotten on a new page:

```
src/app/(management)/layout.tsx   → RequireRole roles={["HR","ADMIN"]}
  cases/, orientation/
src/app/(queue)/layout.tsx        → RequireRole roles={["SERVICE_DESK","TRC"]}
src/app/(admin)/layout.tsx        → RequireRole roles={["ADMIN"]}
```

**A note on `proxy.ts`:** this project is on Next.js 16, where `middleware.ts` has been
renamed to `proxy.ts`. It is *not* the right tool here, for two reasons. The token lives in
`localStorage`, which is not sent with document requests, so `proxy.ts` cannot see it. And
the Next docs are explicit that Proxy "is not intended … as a full session management or
authorization solution" — only optimistic checks. Client guards plus a correct backend are
the right shape. If you later move the token to an httpOnly cookie, `proxy.ts` becomes a
useful *additional* optimistic redirect, never the enforcement point.

### Derive UI affordances from capabilities, not role strings

Several buttons are rendered unconditionally regardless of who is looking:

- `cases/page.tsx` — "+ New case" renders for every role that reaches the page.
- `queue/page.tsx` — status dropdowns and bulk "Mark Complete" render for everyone.
- `orientation/page.tsx` — the four checklist chips are clickable by anyone who loads it.

Once `/auth/me` is authoritative, gate these on capability rather than scattering
`user.role === "HR"` through JSX:

```tsx
const { can } = useAuth();
{can("CASE_CREATE") && <button>+ New case</button>}
```

Have `/auth/me` return the caller's capability list alongside identity. This keeps the
matrix in exactly one place — the server — and the UI stays a projection of it, which is
what the spec's enforcement rule asks for.

---

## 1.5 Per-endpoint remediation table

| Endpoint | Today | Should be |
|---|---|---|
| `GET /api/cases/{id}` | none | `require(CASE_VIEW, id)` |
| `PATCH /api/cases/{id}` | none | `require(CASE_EDIT, id)` |
| `POST /api/cases` | `requireManagement()` | `require(CASE_CREATE)` — HR/ADMIN only |
| `DELETE /api/cases/{id}` | ADMIN | ✓ correct |
| `GET /api/cases/{id}/templates` | `requireManagement()` | HR/ADMIN |
| `GET .../tasks`, `.../tasks/{id}` | none | `require(TASK_VIEW, caseId)` |
| `POST .../tasks` | `requireManagement()` | `require(TASK_CREATE, caseId)` — HR/ADMIN |
| `PATCH .../tasks/{id}` | none | `require(TASK_UPDATE, caseIdOf(id))` + assignee scoping |
| `DELETE .../tasks/{id}` | `requireManagement()` | HR/ADMIN |
| `GET .../tasks/overdue`, `/upcoming` | `requireManagement()` / none; **ignores caseId** | move to `/api/tasks/*`, filter by assignment |
| `GET .../documents`, `/required`, `/{id}` | none | `require(CASE_VIEW, caseId)` + intern-visibility filter |
| `POST .../documents` | `requireManagement()` | HR/ADMIN |
| `POST .../documents/{id}/upload` | none | `require(DOCUMENT_UPLOAD, caseIdOf(id))` |
| `PATCH .../documents/{id}` | `requireManagement()` | `require(DOCUMENT_REVIEW, …)` — HR/ADMIN |
| `DELETE .../documents/{id}` | `requireManagement()` | HR/ADMIN |
| `GET .../forms`, `/{id}` | none | `require(FORM_VIEW, caseId)` |
| `PATCH .../forms/{id}` | none | `require(FORM_SUBMIT, caseIdOf(id))` |
| `POST/DELETE .../forms` | `requireManagement()` | HR/ADMIN |
| `GET .../signatures`, `/{id}` | none | `require(CASE_VIEW, caseId)` |
| `POST .../signatures/{id}/sign` | `requireIntern()` | `require(SIGNATURE_SIGN_AS_INTERN, caseIdOf(id))` |
| `GET /api/orientation/intern/{id}/cohort/{id}` | none | own record, or HR/ADMIN/assigned POC |
| `GET /api/orientation/cohort/{id}` | HR/ADMIN | ✓ correct |
| `PATCH /api/orientation/{id}` | HR/ADMIN | ✓ correct |
| `GET /api/cases/{id}/reimbursements` | none | `require(CASE_VIEW, caseId)` |
| `GET /api/interns/{id}/reimbursements` | none | self, or HR/ADMIN/assigned POC |
| `POST .../reimbursements` | `requireIntern()` | + own-case check; allow ADMIN |
| `PATCH /api/reimbursements/{id}/review` | HR/ADMIN | + POC when assigned (F11) |
| `PATCH /api/notifications/{id}/read` | none | recipient must be caller |
| `GET /api/dashboard/intern` | none | `requireIntern()` (ADMIN allowed) |
| `/api/admin/**` | ADMIN | ✓ correct |

Everything marked "✓ correct" is already right and should not be touched.

## 1.6 Test the matrix directly

The spec calls for this explicitly at line 762: *"an integration test proves each role
receives 403 on every endpoint denied in §3.2."* Since the table above is mechanical, write
it as a parameterized test rather than 100 hand-written cases:

```java
@ParameterizedTest
@MethodSource("permissionMatrix")   // (role, method, path, expectedStatus)
void enforcesSpecMatrix(Role role, HttpMethod method, String path, int expected) { … }
```

Seed one user per role plus two interns in different cases, so own-vs-other is actually
exercised — a single-intern fixture will pass while every ownership bug above is still live.

---

# PART 2 — EVERYTHING ELSE

## 2.1 F5 — Tailwind v4 is installed but the CSS uses v3 directives (critical)

This is the highest-impact non-permission bug, and it is invisible because the build passes.

`package.json` has `tailwindcss@4.3.3` and `@tailwindcss/postcss`. But `src/app/globals.css`
opens with the v3 directives:

```css
@tailwind base;
@tailwind components;
@tailwind utilities;
```

In v4 the entry point is `@import "tailwindcss";`, and the theme is defined in CSS. There is
also no `@config` directive, so `tailwind.config.ts` — which holds the entire MARTA palette —
is never loaded.

I verified this against the actual build output rather than inferring it. `npx next build`
succeeds, and emits a single **5.7 KB** stylesheet. Grepping it:

| Utility | In output? |
|---|:--:|
| `.flex`, `.grid`, `.block`, `.w-full` | yes |
| `.px-10`, `.p-10` | **no** |
| `.text-sm`, `.font-bold` | **no** |
| `.rounded-2xl`, `.shadow-sm` | **no** |
| `.bg-white` | **no** |
| `.bg-marta-navy`, `.text-marta-blue` | **no** |
| `#003A5D` anywhere | **no** |

The only `bg-*` rules that survive in the entire file are `.bg-gradient-to-br` and
`.bg-gradient-to-r`.

The pattern is exact: utilities with static values survive; every utility that resolves
through the theme — all colors, all spacing, all font sizes, all radii, all shadows — is
dropped. So the app currently renders with layout but no color, no padding, no typography.
Every `bg-marta-navy` and `text-marta-blue` in the codebase is inert. **`progress.md`'s
"`npm run build` passes successfully" is true and tells you nothing** — the build passing is
what hid this.

**Fix** — rewrite the top of `globals.css`:

```css
@import "tailwindcss";

@theme {
  --color-marta-navy: #003A5D;
  --color-marta-navy-dark: #002B45;
  --color-marta-blue: #0067B1;
  --color-marta-blue-dark: #004E86;
  --color-marta-orange: #F5821F;
  --color-marta-orange-dark: #C25B00;
  --color-marta-green: #1E874B;
  --color-marta-red: #C0392B;
  --color-marta-yellow: #C77700;
  --color-marta-purple: #6A4CB3;
  --color-marta-slate-50: #F6F9FB;
  --color-marta-slate-100: #EEF3F7;
  --color-marta-slate-200: #E2E8EF;
  --color-marta-slate-300: #C4D0DA;
  --color-marta-slate-400: #8A95A0;
  --color-marta-slate-500: #77848F;
  --color-marta-slate-600: #66727E;
  /* …remaining slate steps from tailwind.config.ts… */

  --font-archivo: "Archivo", sans-serif;
  --font-public-sans: "Public Sans", system-ui, sans-serif;
}
```

Then delete `tailwind.config.ts` — under v4 it is dead weight that reads as the source of
truth and isn't. (The alternative, `@config "../../tailwind.config.ts";`, keeps it working,
but leaves the project straddling two config styles; pick one.)

Also move the Google Fonts `@import` out of CSS and into `next/font`. A CSS `@import` of a
remote stylesheet is a render-blocking round trip on every load, and `next/font` self-hosts
and eliminates the layout shift.

**Verify the fix the same way I verified the bug** — don't trust a green build:

```bash
npx next build && grep -c "003A5D" .next/static/chunks/*.css
```

Expect a non-zero count and a stylesheet in the tens of KB, not 5.7 KB.

## 2.2 F7 — Two pages call endpoints that don't exist

| Page calls | Backend actually exposes | Result |
|---|---|---|
| `GET /api/tasks/upcoming?days=30` | `GET /api/cases/{caseId}/tasks/upcoming` | 404 — Queue always empty |
| `PATCH /api/tasks/{taskId}` | `PATCH /api/cases/{caseId}/tasks/{id}` | 404 — every status change fails |
| `GET /api/orientation/cohort/current` | `…/cohort/{cohortId}` (UUID) | 400 — `"current"` is not a UUID |

`queue/page.tsx` is entirely non-functional: the list never loads and neither the dropdown
nor the bulk actions can succeed. `orientation/page.tsx` catches the failure and calls
`setItems([])`, so it renders "No orientation sessions scheduled" forever — a real error
disguised as an empty state.

`progress.md` marks both pages DONE. They compile; they do not work.

**Fix:**
- Add top-level `/api/tasks/upcoming` and `/api/tasks/{id}`, scoped to the caller's
  assignments. This is the same change recommended in §1.3 Step 5 — it closes the data leak
  and fixes the page in one move.
- Add `GET /api/cohorts/current` (or accept the literal `current` as a sentinel in the
  orientation route) so the frontend has a real way to ask for the active cohort.
- Stop swallowing errors into empty states. An empty list and a failed request must not look
  identical — that is what let this survive to now.

## 2.3 F8 — The role-based dashboards are dead code

`DashboardController` exposes a well-built role-shaped `/api/dashboard`, and
`DashboardService` implements five distinct dashboards. **The frontend never calls any of
them.** Grepping every API call in `frontend-app/src` turns up no `/api/dashboard`.

Instead, `dashboard/page.tsx` calls `/api/cases?size=50` and renders the same generic view
for all six roles — hero, task ring, cases list, notifications. The hardcoded phase strip
always highlights "Offer" regardless of actual phase, and the progress bar is computed
client-side from case totals.

This also contradicts the spec's first principle (line 24): *"Everything is
server-authoritative. No status, permission, or due-date calculation may live only in the
browser."* The dashboard percentages are computed only in the browser today.

`progress.md` claims the Dashboard is "role-adaptive · DONE" and that `api.ts` exports a
`DashboardResponse` interface. Neither is true — there is no such interface in `api.ts`.

**Fix:** call `GET /api/dashboard`, add the five response interfaces to `api.ts`, and branch
rendering on the payload shape. The backend work is already done; this is frontend-only.

## 2.4 F10 — Session dies after 15 minutes

`progress.md` describes `api.ts` as having a "JWT interceptor, 401 auto-refresh." It has
neither. `ApiClient.request` attaches a bearer token and throws on any non-OK response.

Meanwhile:
- Access tokens expire in 15 minutes.
- `AuthResponse` (backend DTO) has **no `refreshToken` field** — only `accessToken`. So the
  7-day refresh token described in `progress.md` is never returned to the client.
- `POST /api/auth/refresh` exists and reads the token from the `Authorization` header, but
  nothing can call it usefully without a refresh token to send.

Net effect: 15 minutes after login every request fails with a raw `Error`, pages fall into
`.catch(console.error)`, and the user sees blank sections with no indication they need to
log in again.

**Fix:**
1. Add `refreshToken` to `AuthResponse` and populate it in `AuthService.login`.
2. Store it client-side and add a 401 interceptor in `ApiClient.request` that refreshes once
   and replays the original request, de-duplicating concurrent refreshes so a page issuing
   three parallel calls doesn't fire three refreshes.
3. On refresh failure, `clearToken()` and redirect to `/login`.
4. Have `POST /api/auth/refresh` reject access tokens presented as refresh tokens — add a
   `typ` claim and verify it, otherwise a stolen access token silently renews itself forever.

## 2.5 F12 — No tests

`backend/src/test` does not exist. There are no `.test.tsx` / `.spec.ts` files in
`frontend-app`. For a system whose entire correctness argument is a permission matrix, this
is the gap that lets §1.2 happen and stay.

Minimum bar before further feature work:
- The parameterized matrix test from §1.6 — highest value per line in the project.
- `AuthorizerTest` covering own-vs-other and assigned-vs-unassigned for each role.
- A frontend smoke test asserting `Sidebar` renders the right nav per role, and that
  `RequireRole` redirects.

## 2.6 Smaller items

**F14 — JWT secret default.** `application.yml` has
`secret: ${JWT_SECRET:your-256-bit-secret-key-change-in-production-please}`. The env var
override is correct, but the fallback means a misconfigured deploy boots successfully with a
publicly-known signing key, and anyone can then forge an `ADMIN` token. Fail startup instead
when `JWT_SECRET` is unset in a non-dev profile.

**Two frontend directories.** `frontend/` holds `.dc.html` mockups, `support.js`, and a
duplicate `UI.md`; `frontend-app/` is the real app. Move `frontend/` to `design/` or delete
it — right now the two names are one tab-completion apart and there is no README saying which
is live.

**`next.config.ts` rewrite is dead.** It proxies `/api/*` → `localhost:8080`, but `api.ts`
sets `API_BASE` to `http://localhost:8080` directly, so every request bypasses the rewrite
and goes cross-origin — which is why `CorsConfig` is load-bearing. Pick one: set
`API_BASE = ""` to use the proxy (same-origin, no CORS, and cookie auth becomes possible
later), or delete the rewrite. Keeping both means two configs where one is a decoy.

**Hardcoded CORS origins.** `localhost:3000` / `:3001` are compiled in. Move to a property
before any deploy.

**No audit log.** Spec §3.2 grants "View audit log" to HR and ADMIN and the data model
describes an append-only audit entity (spec line 404). No such entity, table, or endpoint
exists. Flagging it as unbuilt scope rather than a defect — but the permission row above
references a thing that isn't there.

**Forms tab.** Case Detail still shows "coming soon"; `/api/forms/*` is never called from the
frontend. Already tracked in `progress.md`.

## 2.7 F13 — `progress.md` is misleading

Worth correcting, because the next agent will read it as ground truth and build on claims
that aren't so:

| Claim | Reality |
|---|---|
| "Next.js 15" | Next.js **16.2.12** — `middleware.ts` is now `proxy.ts` |
| "Tailwind CSS" (implied v3) | Tailwind **v4.3.3**, misconfigured — see §2.1 |
| "RBAC in every service method" | Zero RBAC in any service; it's in controllers, inconsistently |
| "`policy/*.java`" (plural) | One file, `Policy.java` |
| "`api.ts` — JWT interceptor, 401 auto-refresh" | Neither exists |
| "`api.ts` — `DashboardResponse` interface" | Not present |
| "Dashboard — role-adaptive — DONE" | One generic view; `/api/dashboard` never called |
| "Queue — DONE" | Calls non-existent endpoints; non-functional |
| "Orientation — DONE" | Calls `/cohort/current`; always renders empty |
| "17 JPA entities" | Package is `com.marta.onboarding`, not `com.marta.internonboarding` as the file map states |
| "Documents 17–21 not intern-visible" | Not implemented anywhere |
| "`npm run build` passes" | True, and it masked §2.1 — passing build ≠ working app |

Add a convention to `progress.md`: **DONE means verified working against a running backend**,
not "compiles."

---

## 3. Suggested order

1. **§2.1 Tailwind.** One file. Until it's fixed you cannot visually verify anything else,
   and every UI change you make is unobservable.
2. **§1.3 Authorizer + §1.5 table.** The security work. Do it as one pass so the matrix lands
   coherently rather than endpoint-by-endpoint.
3. **§1.4 `/auth/me` + `RequireRole`.** Depends on step 2 being real, or the UI is hiding
   things the API still serves.
4. **§1.6 matrix tests.** Immediately after, while the table is fresh — this is what keeps
   step 2 from regressing.
5. **§2.2 broken endpoints + §2.4 token refresh.** Makes the app usable end-to-end.
6. **§2.3 real dashboards.** Backend already done; pure frontend work.
7. Then the remaining `progress.md` "Next Steps" — `/my-interns`, `/admin`, Forms tab.

Steps 1–3 are the ones I'd treat as blocking. Everything from step 5 down is ordinary
feature work that the current state was already tracking.

---

## Appendix — how the permission findings were verified

- `Policy.java` read in full; `grep` for `requireRole|requireManagement|requireIntern|isAdmin|
  isHr|isIntern|isPoc|isServiceDesk|isTrc` across `service/` returns **zero** matches — the
  two hits are `request.isRequired()` in `DocumentService`, unrelated.
- `grep` for `@PreAuthorize|@Secured|@RolesAllowed` across the backend returns zero;
  `@EnableMethodSecurity` is on in `SecurityConfig` but no method-level annotations use it.
- `SecurityConfig` confirms `.anyRequest().authenticated()` — authentication only, no
  authorization rules at the filter chain.
- All 12 controllers read in full; the §1.5 table is a direct transcription.
- All 13 frontend files read in full; endpoint list extracted by `grep` over `src/`.
- §2.1 verified by running `npx next build` and grepping the emitted stylesheet, not by
  reading config.
