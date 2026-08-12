# MARTA Technology Intern Onboarding Portal

A web portal for onboarding MARTA Technology interns — tracking cases from offer acceptance through
document collection, IT provisioning, and first-day readiness.

Spring Boot 3.4 (Java 21) · Next.js 16 · Postgres 16 · Azure Blob Storage

## Running locally

```bash
docker compose up --build
```

Then start the frontend:

```bash
cd frontend-app
npm install
npm run dev
```

- API: http://localhost:8080
- App: http://localhost:3000

## Tests

```bash
cd backend && mvn verify
cd frontend-app && npx tsc --noEmit && npm run lint && npm run build
```

The backend suite needs Docker for Testcontainers. CI runs everything before deploying.

## Project layout

```
backend/        Spring Boot API
frontend-app/   Next.js frontend
docs/           Specs, deployment runbook, testing guide
```

## Deploying

Merges to `main` deploy to Azure Container Apps via `.github/workflows/deploy.yml`, gated on the
`production` GitHub Environment. Configuration comes from GitHub Secrets and Variables.

See `docs/deployment.md` for the runbook — required configuration, first-administrator bootstrap,
and account setup.
