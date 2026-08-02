# MARTA Technology Intern Onboarding Portal

Spring Boot 3.4 (Java 21) + Next.js 16, Postgres 16, Azure Blob Storage.

- `docs/specs.md` — ground truth for what the product does
- `docs/role-ux.md` — what each role's UI should be
- `docs/evaluation.md` — audit of the codebase against the spec

---

## Running locally

```bash
docker compose up --build
```

- API: http://localhost:8080
- App: http://localhost:3000 (run separately — see below)

```bash
cd frontend-app
npm install
npm run dev
```

### Signing in

Compose sets `SPRING_PROFILES_ACTIVE=dev`, which seeds one account per role:

| Email | Role |
|---|---|
| `admin@marta.com` | ADMIN |
| `hr@marta.com` | HR |
| `servicedesk@marta.com` | SERVICE_DESK |
| `poc@marta.com` | POC |
| `intern1@example.com` | INTERN |

Password: **`dev-only-change-me`**, or whatever `DEV_SEED_PASSWORD` is set to.

> **The old `password123` accounts are gone.** They were created by a Flyway migration that ran in
> *every* environment — production included — with a hash committed to the repo, and the login page
> offered one-click sign-in for each. Anyone reaching a deployed login page was one click from ADMIN.
> Dev logins now come from `DevDataSeeder`, which is `@Profile("dev")` and cannot exist in
> production.

Without the `dev` profile there are **no users at all** — see the next section.

### Mail in development

No SMTP required. `DevMailConfig` writes every outgoing message to **`tmp/mail/*.eml` in the repo
root**, bind-mounted out of the container. Activation codes, reset links and notifications all land
there.

To read the newest one:

```bash
ls -t tmp/mail | head -1
grep -o 'http://[^"]*activate?token=[A-Z0-9]*' tmp/mail/$(ls -t tmp/mail | head -1) | head -1
```

Or open the `.eml` in any mail client.

> The bind mount matters. Without it these files are written inside the container and are invisible
> from the host, which makes the adapter close to useless — you can see "email sent" in the logs and
> still have no way to read the link.

---

## Deploying

`.github/workflows/deploy.yml` builds both images, deploys them to Azure Container Apps, applies the
backend configuration, and then smoke-checks the result. It runs on merge to `main` and on manual
dispatch, gated on the `production` GitHub Environment — attach a required reviewer there if you
don't want every merge to reach users immediately.

Configuration comes from GitHub **Secrets** and **Variables**, applied by the workflow rather than
clicked into the portal, so it is reviewable and reproducible.

### Repository variables (not secret)

| Variable | Purpose |
|---|---|
| `NEXT_PUBLIC_API_URL` | Where the frontend proxies `/api/*`. **Build-time only** — see the warning below. |
| `FRONTEND_BASE_URL` | Public URL of the portal. Used for links in outgoing mail and for CORS. |
| `BOOTSTRAP_ADMIN_EMAIL` | Who receives the first administrator invitation. |
| `MAIL_FROM` | Address outgoing mail is sent from. **Must be authorised by your provider.** |

### Repository secrets

`AZURE_CREDENTIALS` · `ACR_USERNAME` · `ACR_PASSWORD` · `SPRING_DATASOURCE_URL` · `DB_USERNAME` ·
`DB_PASSWORD` · `JWT_SECRET` · `AZURE_STORAGE_CONNECTION_STRING` · `MAIL_HOST` · `MAIL_PORT` ·
`MAIL_USERNAME` · `MAIL_PASSWORD`

> **`NEXT_PUBLIC_API_URL` must be a build argument.** `next.config.ts` resolves the rewrite
> destination during `next build` and bakes it into `routes-manifest.json`; the standalone image
> does not ship the config file, so nothing re-reads it at startup. Set it at runtime and it is
> silently ignored — the deployed app proxies every API call to `localhost:8080` inside its own
> container and nothing works. The workflow passes it via `build-args`; keep it that way.

> **`MAIL_FROM` has no default, deliberately.** Mail was built with `To`, `Subject` and `Text` but
> no `From` header. The `dev` profile writes `.eml` files and never validates, so this looked
> correct locally and failed on the first live send with `550 MIME message is missing 'From'
> header` — losing the bootstrap administrator's own activation email. Guessing an address is no
> better: providers reject an unverified sender exactly as hard as a missing one. Set it to a
> verified single sender or an address on a domain you have authenticated.

Two further notes on defaults:

- `AZURE_STORAGE_CONNECTION_STRING` has **no default**. The backend will not start without it.
- `API_DOCS_PUBLIC` defaults to `false`. Swagger describes every endpoint; leave it off.
- Never set `SPRING_PROFILES_ACTIVE=dev` on a deployed instance. `DevDataSeeder` refuses to seed
  when `FRONTEND_BASE_URL` is not localhost, but the profile also diverts all mail to files.

### The first administrator

A fresh deployment has no users. Creating one requires `USER_MANAGE`, which requires being signed in
as an ADMIN — so without help the system cannot be entered at all.

Set `BOOTSTRAP_ADMIN_EMAIL` on the first deploy. When no ADMIN exists, `AdminBootstrap` creates that
account in `INVITED` status and issues an 8-character activation code, valid 14 days, single use. The
code is emailed **and** written to the startup log:

```
════════════════════════════════════════════════════════════════
 Created first administrator — you@marta.com
 Activate at: https://portal.example.com/activate?token=K7MNP2QR
 This code expires in 14 days and can be used once.
════════════════════════════════════════════════════════════════
```

Open that link, choose a password, and you're in.

No password is accepted from configuration, deliberately: nothing is left sitting in an environment
variable or a deployment manifest, and the first admin picks their own password under the same rules
as everyone else. Logging the code is a conscious trade — anyone who can read startup logs during
that window could claim the account — accepted because the alternative is a deployment with a
misconfigured mailer having no way in at all. It only ever fires when zero ADMINs exist, and it
re-issues if the code expires before anyone uses it.

---

## How accounts get created

| Who | Created by | How |
|---|---|---|
| First ADMIN | `AdminBootstrap` | `BOOTSTRAP_ADMIN_EMAIL` on first deploy |
| Staff (HR, Service Desk, POC, ADMIN) | An ADMIN | **User Accounts** (`/admin`) → Create Account |
| Interns | HR | **Cases** → Record acceptance → Invite new |

### Setting up a round of testing

Giving testers accounts uses the same flow, no seeding required:

1. Activate the bootstrap admin from the email (or the log line).
2. **User Accounts → Create Account** for each staff tester — pick their role and set an initial
   password. They can sign in straight away; no activation email needed, and each has their own
   credentials rather than a shared one.
3. For intern testers, sign in as HR and **Record acceptance → Invite new** using an address they can
   actually open. They receive a real activation email and choose their own password.
4. Send them `docs/testing-guide.md` with the URL filled in.

Before inviting anyone, walk the flow yourself once — especially **uploading and downloading a
document**, which is the least-proven path and has never run against real Azure Storage. Then check
**Delivery Log** (`/delivery`, ADMIN) filtered to Failed: empty means mail is genuinely working.

§3 restricts user management to ADMIN, so HR cannot create staff — HR previously could, and could
mint itself an ADMIN. HR invites *interns* through a narrower grant (`INTERN_INVITE`) that forces the
role, so it cannot be used to create anything else.

Locked out? **Forgot your password?** on the sign-in page emails a reset link, valid one hour.

---

## Tests

```bash
cd backend && mvn verify          # 70 tests; needs Docker for Testcontainers
cd frontend-app && npx tsc --noEmit && npm run lint && npm run build
```

`MigrationTest` and `SchemaValidationTest` run Flyway and boot the app against a real Postgres with
`ddl-auto=validate`, so a migration that disagrees with an entity fails the build. CI runs all of it
before deploying.

---

## Known gaps

- **Not yet run end to end.** The blob upload/download round-trip and real mail delivery are
  untested — they need Azurite and an SMTP server respectively.
- **In-portal forms** are unseeded. §1 Stage 2 says "forms" without saying which, and §0 forbids
  inventing business rules. Readiness counts whatever exists, so seeding needs no code change.
- **POC prep steps** are in §4 but nothing creates a POC-owned task.
- Rate limiting is in-memory, so it is per-instance. Move it to Redis or the ingress before scaling
  horizontally.
