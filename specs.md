# specs.md — MARTA Technology Intern Onboarding Portal

**Status:** authoritative. Supersedes `technology-intern-onboarding-portal-spec.md` wherever
the two disagree.

## 0. How to read this document

`technology-intern-onboarding-portal-spec.md` (v2.0, 861 lines) was written before the
process was pinned down. Much of it is good and still applies — the deadline math, the
activation flow, the notification-as-data pattern, the upload pipeline. Some of it invents
structure that does not match how onboarding actually runs at MARTA Technology.

This document resolves that:

- **§1–§6 are ground truth.** They describe what the product does. Build these.
- **§7 is carried over** from the old spec — the parts that are genuinely true and needed,
  cited by section so you can go read the detail there.
- **§8 is explicitly cut or deferred.** Do not build these because the old spec says so.
- **§9 is the delta** against what is in the repo today.

Rule of thumb: if §1–§6 says something, it wins. If §1–§6 is silent and the old spec has a
sensible answer, use it and note it. If neither covers it, ask — do not invent a business
rule.

---

## 1. The canonical flow

This is the whole product in one sequence. Everything else in this document exists to
support it.

### Stage 0 — Offer (outside the portal entirely)

1. HR emails the internship offer letter to the candidate.
2. The candidate signs it and emails it back to HR.

**There is no portal interaction in this stage.** The candidate has no account, no login,
no activation link. The portal does not send the offer, does not collect the signature, and
does not track the candidate before acceptance.

This is the single largest correction to the old spec, which modeled the offer letter as a
portal artifact with an `offerLetterFileId` and an `OFFER_ACKNOWLEDGEMENT` signature type.
It is email, by design, and it stays email.

### Stage 1 — Acceptance and activation

3. HR receives the signed offer and records the acceptance in the portal. This is the first
   moment the portal knows the intern exists. HR creates the case here — school, department,
   start and end dates, assigned POC (if any), acceptance date.
4. The portal creates the intern's user account in `INVITED` status and emails an
   **activation link**. This is the intern's first contact with the system.
5. The intern opens the link, sets a password, and lands on their onboarding page.

### Stage 2 — Intern does their part

This is where the intern spends nearly all their time in the portal. Three things:

6. **Document uploads and sign-offs.** School documents, work authorization, and the
   in-portal forms and acknowledgements. Upload, HR reviews, correction cycle if needed.
7. **Onboarding videos.** The intern watches a set of required videos in the portal and
   their completion is tracked as part of readiness. *(New — not in the old spec at all.)*
8. **Onboarding date selection.** HR publishes a set of candidate onboarding dates. The
   intern picks one from those options. *(The old spec had HR assigning the intern to a
   session; that is inverted. HR offers, the intern chooses.)*

### Stage 3 — Setup work, triggered by acceptance

9. On offer confirmation, the portal emails **Service Desk**. They own the setup work:
   - request the laptop
   - submit the Breeze Card request
   - activate the work email account

   Each of these is one checklist step. Service Desk does the real work in their own
   systems and comes back to the portal to **mark the step complete** so everyone can see it.

10. The portal also emails **HR** to request the **badge application**.

Stage 3 runs in parallel with Stage 2. It is not gated on the intern finishing their
documents — Service Desk needs the lead time.

### Stage 4 — Orientation and completion

11. On the selected onboarding date, the day-of steps get recorded: photo, badge, laptop
    handover, credentials.
12. When every required step is complete, the case is complete.

### The one-line summary

> Everyone in the portal needs to see where an intern is in the process, and mark their own
> steps complete. The intern is the only role that does substantial data entry.

---

## 2. Roles

| Role | What they actually do |
|---|---|
| `INTERN` | Uploads documents, signs forms, watches onboarding videos, selects onboarding date, views own progress. **The only heavy-interaction role.** |
| `HR` | Records offer acceptance, creates cases, reviews documents, publishes onboarding date options, applies for badges, records day-of steps, closes the case. |
| `SERVICE_DESK` | Marks setup steps complete: laptop, Breeze Card, work email. See §2.1. |
| `POC` | The intern's supervisor. Sees assigned interns' progress, marks their own prep steps complete. Light-touch. |
| `ADMIN` | Manages users and templates. Superset of HR. |

### 2.1 TRC is not a role — this is a change

The old spec defines `TRC` (Technology Resource Center) as a sixth role owning the Breeze
Card and technology-package queue.

**Remove it.** TRC does the same *kind* of thing Service Desk does: take a request, do the
work outside the portal, come back and mark the step complete. Requesting a laptop,
activating an email, and submitting a Breeze Card request are one category of work with one
interaction model. Splitting them across two roles adds a permission axis, a queue, a
notification type, and a dashboard for zero behavioral difference.

Breeze Card steps become ordinary `SERVICE_DESK` checklist items. If MARTA later needs
routing between the two teams, that is a *label on the task*, not a role — add a
`team` / `queue` field to the task and filter the queue by it. Do not reintroduce the role.

### 2.2 POC is real but light

Keep `POC`. Supervisors do need to see their interns' progress. But the POC does not drive
the flow, and nothing blocks on them in the core path. Parking reimbursement — the old
spec's main POC feature — moves to §8 as an add-on.

---

## 3. Permissions

Same enforcement rule as before, and it is the right one:

> Permissions are checked in a single server-side `authorize(user, action, resource)`
> module. Route handlers call it; the UI only hides what the policy would deny.

`O` = own case only · `A` = assigned cases only · `✓` = all · `—` = none

| Capability | INTERN | HR | SERVICE_DESK | POC | ADMIN |
|---|:--:|:--:|:--:|:--:|:--:|
| View own dashboard | ✓ | ✓ | ✓ | ✓ | ✓ |
| **View case progress** | O | ✓ | ✓ | A | ✓ |
| Record offer acceptance / create case | — | ✓ | — | — | ✓ |
| Edit internship dates / POC | — | ✓ | — | — | ✓ |
| Upload documents | O | ✓ | — | — | ✓ |
| Review / approve documents | — | ✓ | — | — | ✓ |
| Submit in-portal forms | O | — | — | — | ✓ |
| Watch / record video completion | O | — | — | — | ✓ |
| Publish onboarding date options | — | ✓ | — | — | ✓ |
| Select onboarding date | O | ✓ | — | — | ✓ |
| Mark setup step complete | — | ✓ | ✓ | — | ✓ |
| Mark supervisor prep step complete | — | ✓ | — | A | ✓ |
| Record badge application | — | ✓ | — | — | ✓ |
| Record day-of steps | — | ✓ | — | — | ✓ |
| Mark onboarding complete | — | ✓ | — | — | ✓ |
| Manage users & templates | — | — | — | — | ✓ |
| View audit log | — | ✓ | — | — | ✓ |

### 3.1 The visibility row is deliberately wide

"View case progress" is `✓` for Service Desk, not `A`. This follows directly from the ground
truth: *everyone needs to see where an intern is at in the process.* Service Desk cannot
answer "is this intern ready?" if they can only see cases they happen to hold a task on.

But **visibility is not the same as PII access.** Progress view means: phase, step
completion, who is blocking, dates. It does **not** include document contents, form
contents, date of birth, home address, or personal email. Those stay `O` / HR / ADMIN.

Implement this as two distinct actions, not one:

```java
CASE_VIEW_PROGRESS   // wide — phase, steps, blockers, dates
CASE_VIEW_DETAIL     // narrow — documents, forms, PII
```

Collapsing them into one action is the mistake that produces either a useless queue or a
PII leak. The old spec's single "View case detail" row is exactly that collapse.

---

## 4. What each role sees

### Intern — "My Onboarding" (the main screen of the product)

Phase stepper · progress ring · "needs your attention" list sorted by due date with overdue
in red · document upload list with per-item status · **onboarding video list with watched /
not-watched state** · **onboarding date picker showing HR's published options, or the
selected date once chosen** · forms with completion checkmarks · POC name and email.

### HR

Counters (active cases, documents awaiting review, overdue items, ready for orientation) ·
case table with Intern / Department / Start Date / Phase / Docs / Steps / Readiness ·
document review queue · onboarding date option management · badge application list ·
day-of console.

### Service Desk

One flat queue: Intern, Step, Due Date, Status. Inline status change, notes field, bulk
mark-complete. Grouped by intern, overdue pinned to top. Plus read access to the
progress view of any case.

### POC

Card per assigned intern: name, start date, progress bar, blockers, onboarding date, own
prep steps.

### Admin

Everything HR has, plus user management, template editors, notification delivery log.

---

## 5. Data model changes

Against what the old spec defines and what the repo has today.

### 5.1 New — onboarding videos

```
OnboardingVideo
  id, code (unique), title, description?, url, durationSeconds?,
  isRequired (bool, default true), sortOrder, isActive

VideoProgress
  id, caseId (FK), videoCode, watchedAt?, completedAt?, lastPositionSeconds?
  unique (caseId, videoCode)
```

Required videos count toward readiness. Track completion honestly — if you cannot verify
watch-through from the player, record intern self-attestation and label it as such in the
UI rather than implying verification you don't have.

### 5.2 New — onboarding date options

Replaces the old spec's `OrientationSession` + `OrientationAttendance` assignment model,
where HR assigned the intern. Inverted:

```
OnboardingDateOption
  id, sessionDate, startTime, endTime, location, capacity,
  isPublished (bool), cohortId?, isActive

OnboardingDateSelection
  id, caseId (FK, unique), optionId (FK), selectedAt, selectedByUserId
```

Rules:
- HR publishes options; only `isPublished` options are visible to interns.
- The intern selects one. Selection is capacity-checked at write time inside the
  transaction, not on read — otherwise two interns racing for the last slot both succeed.
- HR can override or reassign a selection (audited).
- Changing the selected date recalculates any deadline anchored to it (§7.2).

### 5.3 Changed — offer letter leaves the data model

Drop `offerLetterFileId` and the `OFFER_ACKNOWLEDGEMENT` signature type. The offer lives in
email (§1 Stage 0). Keep `offerAcceptedAt` — it is still the anchor for deadline math and
the trigger for Stage 3, HR just types it in rather than the portal deriving it.

### 5.4 Changed — remove TRC

- Drop `TRC` from the `Role` enum.
- Migrate existing `TRC` users and any `TRC`-owned task templates to `SERVICE_DESK`.
- Collapse `TaskCategory.TRC_RESOURCES` into the IT/setup category, or keep it purely as a
  display grouping with no permission meaning.
- Drop the `TRC_TASKS_ASSIGNED` notification type; Service Desk's digest covers it.

This is a Flyway migration, not just an enum edit — there is seed data referencing `TRC`.

### 5.5 Setup steps (the Service Desk checklist)

The three named in ground truth, plus badge:

| code | title | owner | anchor | offset |
|---|---|---|---|---|
| `IT_REQUEST_LAPTOP` | Request laptop | SERVICE_DESK | INTERNSHIP_START | −7 |
| `IT_ACTIVATE_WORK_EMAIL` | Activate work email account | SERVICE_DESK | INTERNSHIP_START | −7 |
| `IT_SUBMIT_BREEZE_CARD_REQUEST` | Submit Breeze Card request | SERVICE_DESK | INTERNSHIP_START | −7 |
| `HR_APPLY_FOR_BADGE` | Apply for building badge | HR | INTERNSHIP_START | −5 |

All four are created and notified **at case creation**, not gated on document approval —
the old spec's BR-04, which is correct and should be kept.

---

## 6. Notifications

The old spec catalogs 13 types. Ground truth needs these, and they map to real emails
someone actually sends today:

| # | Type | Trigger | Recipient |
|---|---|---|---|
| 1 | `ACCOUNT_ACTIVATION` | HR records acceptance | Intern — contains the activation link |
| 2 | `SERVICE_DESK_SETUP_REQUESTED` | Case created | All Service Desk — one digest listing laptop / email / Breeze Card |
| 3 | `HR_BADGE_APPLICATION_REQUESTED` | Case created | HR |
| 4 | `DOCUMENT_ACTION_REQUIRED` | Document rejected or correction requested | Intern |
| 5 | `DOCUMENT_APPROVED` | Document approved | Intern |
| 6 | `ONBOARDING_DATE_CONFIRMED` | Intern selects a date | Intern, cc POC and HR |
| 7 | `DEADLINE_REMINDER` | Item due in 7 / 3 / 1 days | Owner of the item |
| 8 | `ITEM_OVERDUE` | Past due, still open | Owner, cc HR |
| 9 | `ONBOARDING_COMPLETE` | Case complete | Intern, POC, HR |

Types 1, 2, and 3 are the three emails named explicitly in ground truth. Keep the old spec's
mechanics wholesale (§7.4): notifications are rows written in-transaction, a worker sends
them, `dedupeKey` makes the scheduler idempotent.

Dropped from the old catalog: `OFFER_ACCEPTED_WELCOME` (folded into activation — one email,
not two), `TRC_TASKS_ASSIGNED` (no TRC), `BREEZE_CARD_APPLICATION_REQUIRED` (Service Desk
submits it, not the intern), `PARKING_REIMBURSEMENT_REMINDER` (add-on), `POC_ONBOARDING_REMINDER`
(weekly nag; add-on).

---

## 7. Carried over from the old spec

These are correct and still needed. Build to the referenced section — don't re-derive.

| Topic | Old spec § | Why it stays |
|---|---|---|
| **Activation code flow** | §9.1 | Matches ground truth exactly: 8-char single-use code, 14-day expiry, `INVITED → ACTIVE`. Keep the SSO seam — MARTA will want it. |
| **Deadline math** | §5.2 | Dates derived from internship start, weekend roll-forward, clamp to today+2, recalculate open items when dates change. Users never type a due date. |
| **Notifications as data** | §6.3–§6.4 | Row first, worker sends, dedupe key, exponential backoff, file adapter in dev. Never send inline from a request handler. |
| **File upload pipeline** | §9.2 | Magic-byte sniffing (not extension), size cap, filename sanitization, SHA-256, no direct storage URLs, downloads always `attachment`. Non-negotiable. |
| **Document review machine** | §5.4 | Versioned resubmission, `isCurrent` flag, mandatory comment on reject/correction. The correction cycle is real and interns hit it. |
| **Server-authoritative rule** | §0 rule 3 | No status, permission, or deadline computed only in the browser. |
| **Audit log** | §4.3, BR-15 | Append-only, one row per state change. HR and Admin can read it. |
| **Readiness as explainable value** | §5.5 BR-07, §16.6 | When a case isn't ready, name the specific blockers. This is the feature that answers "is this intern ready?" — the problem the product exists to solve. |
| **Setup work not gated on documents** | BR-04 | Service Desk needs lead time. Keep. |
| **One active case per intern** | BR-02 | Partial unique index. Keep. |
| **PII minimization** | §12.3 | No SSN, no bank details, no driver's license. DOB and address are the most sensitive fields stored, restricted to HR/Admin and the owning intern. |
| **Error handling / typed errors** | §9.4 | Consistent envelope, `X-Request-Id`, never leak stack traces. |
| **Accessibility floor** | §11 | WCAG 2.1 AA, 360 px minimum width, status never conveyed by color alone. |

### 7.1 Business rules that survive

Renumbered against this document; old IDs in brackets.

| ID | Rule |
|---|---|
| **BR-01** [BR-01] | A case exists only after HR records offer acceptance. `offerAcceptedAt` is required at creation. |
| **BR-02** [BR-02] | One non-terminal case per intern. |
| **BR-03** [BR-03] | Deadlines are derived, not typed. HR may shift one item ±14 days with an audited reason. |
| **BR-04** [BR-04] | Setup steps are created and notified at case creation, not gated on document approval. |
| **BR-05** *(new)* | An intern may select only a published, non-full date option. Capacity is enforced in-transaction. |
| **BR-06** *(new)* | Required onboarding videos must be recorded complete before readiness. |
| **BR-07** [BR-07] | Readiness requires: all blocking steps complete or waived, all required documents approved, required forms submitted, required videos complete, and an onboarding date selected. |
| **BR-08** [BR-08] | A case cannot complete before the day-of steps are recorded. |
| **BR-09** [BR-11] | Day-of completion requires photo, badge, laptop, and credentials all recorded. |
| **BR-10** [BR-14] | Withdrawing a case cancels queued notifications and freezes steps read-only. |
| **BR-11** [BR-15] | Every state-changing action writes exactly one audit row. |

Each `BR-xx` maps to at least one test named after it. That convention from the old spec is
good and cheap — keep it.

---

## 8. Cut or deferred

Do not build these because the old spec describes them. Each is either contradicted by
ground truth or is an add-on that can land later without reshaping anything.

**Cut — contradicted by ground truth**

| Item | Old spec § | Why |
|---|---|---|
| `TRC` role | §3.1 | Same interaction model as Service Desk. See §2.1. |
| Offer letter in-portal | §4.3, §14.1 | Offer is email, start to finish. |
| `OFFER_ACKNOWLEDGEMENT` signature | §4.1 | Signed on paper, in email, before the portal knows the intern exists. |
| HR-assigns-orientation model | §4.3, §10 | Inverted — HR publishes options, intern selects. |
| Intern-filled Breeze Card application | §4.3, §14.1 | Service Desk submits the request. If MARTA later needs intern-supplied details, add fields to the setup step, not a separate form + application entity + status machine. |
| Two emails at acceptance | §6.1 types 1+2 | One activation email. |

**Deferred — genuine add-ons, build after the core flow works end to end**

| Item | Old spec § | Note |
|---|---|---|
| Parking reimbursement | §4.3, BR-12, BR-13 | Entity already exists in the repo. Leave it; don't wire it into the core path or readiness. |
| Four HR signatures | §4.3, BR-06 | The acknowledgements the intern signs in Stage 2 are in scope. The separate HR-captured four-signature ceremony is not, until someone confirms it still happens. Old spec §15 Q1/Q2 flags it as unresolved — it was never resolved. |
| Weekly POC digest, monthly parking reminder | §6.1 types 10, 11 | Nice, not load-bearing. |
| Cohort / bulk onboarding | §15 Q10 | `Cohort` exists in the repo. Multiple interns can share a date option, which is most of the value. |
| CSV export | §1.3 | |
| Admin template editors | §10 Admin | Seed the templates; edit via migration until someone actually needs the UI. |
| Antivirus scanning | §4.3 `ScanStatus` | Keep the enum and the `PENDING` default so the seam exists. No scanner in v1. |
| Real SSO | §9.1 | Keep the seam. |

**Note on the old spec's stack table (§7):** it specifies Next.js + Prisma + Auth.js +
node-cron. The repo is Spring Boot + JPA + Flyway + JWT with a Next.js frontend. The repo
wins — that decision is made and the backend is built. Read §7 of the old spec for
*intent*, not for technology choices.

---

## 9. Delta against the repo today

Current state: the `fix.md` remediation landed — `policy/Authorizer.java`, `policy/Action.java`,
`components/RequireRole.tsx`, route groups `(management)` / `(queue)` / `(admin)`, and an
`/activate` page all exist. What follows is what this document changes on top of that.

### 9.1 Must change

| # | Change | Touches |
|---|---|---|
| 1 | **Remove `TRC`.** Enum, the 7 code references, seed data, the `(queue)` route group's allowed roles, `Sidebar` nav. Flyway migration to move existing rows to `SERVICE_DESK`. | Backend + frontend + migration |
| 2 | **Split `CASE_VIEW` into `CASE_VIEW_PROGRESS` and `CASE_VIEW_DETAIL`.** `Action.java` has one `CASE_VIEW`; §3.1 needs two. Service Desk gets wide progress, narrow detail. | `Action.java`, `Authorizer.java` |
| 3 | **Add onboarding videos.** New entities (§5.1), migration, intern UI, readiness input. Nothing exists today. | Full stack |
| 4 | **Invert orientation to date selection.** `OrientationChecklist` today is an HR-driven day-of checklist with no intern-facing date choice. Add the option/selection entities (§5.2) and the intern picker. Keep the existing day-of checklist — that part is right. | Full stack |
| 5 | **Add the four setup steps** (§5.5) to seed data with the right owners and anchors. | Migration |
| 6 | **Rework notifications to the §6 list.** Drop `TRC_TASKS_ASSIGNED`, fold the welcome email into activation, add `SERVICE_DESK_SETUP_REQUESTED`, `HR_BADGE_APPLICATION_REQUESTED`, `ONBOARDING_DATE_CONFIRMED`. | Backend |
| 7 | **Drop `offerLetterFileId`** and the `OFFER_ACKNOWLEDGEMENT` signature type. Keep `offerAcceptedAt`. | Migration + entities |

### 9.2 Still outstanding from `fix.md`

These were identified and are not superseded by anything here:

- Tailwind v4 configuration — verify the emitted stylesheet actually contains `#003A5D`,
  not just that the build passes.
- Token refresh: `AuthResponse` needs a `refreshToken` field and `api.ts` needs a 401
  interceptor.
- The permission matrix test (§3 here is now the matrix to test against, not old §3.2).
- Frontend must call `GET /api/dashboard` rather than deriving a generic view from
  `/api/cases`.

### 9.3 Build order

1. Remove TRC and split the view actions — smallest change, unblocks the permission tests.
2. Setup steps + the three ground-truth notification types. This makes Stage 3 real.
3. Onboarding date options and selection. This makes Stage 2 real.
4. Onboarding videos.
5. Readiness recomputed over the new inputs (videos, date selection).
6. Everything in §8's deferred list, if and when someone asks for it.

---

## 10. Done means

1. HR records an acceptance and the intern receives exactly one activation email.
2. The intern activates, uploads documents, watches the required videos, and picks an
   onboarding date — without a single email attachment.
3. Service Desk receives one digest at case creation and can clear laptop, work email, and
   Breeze Card from one queue.
4. HR receives the badge application request automatically.
5. Any role can open a case and see, in one screen, exactly which step the intern is on and
   who is holding it up.
6. When a case is not ready, the UI names the specific blockers rather than showing a
   percentage.
7. No role can see document contents or PII for a case they have no business seeing, and
   there is a test per role per endpoint proving it.
