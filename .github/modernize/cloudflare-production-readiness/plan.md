# Modernization Plan: ServiBrief Cloudflare Production Readiness

**Project**: ServiBrief
**Scope**: Assessment and planning only. This plan authorizes no execution,
deployment, credential change, data migration, or irreversible external action.

## Technical Framework

- **Frontend**: React/Vite; `VITE_API_URL` with `/api/v1` fallback
- **Backend**: Java 21, Spring Boot 4.2, Maven
- **Application**: Spring Security, servlet sessions, Google OAuth, Resend
- **Database**: File-backed H2 in development; MSSQL profile in production
- **Persistence**: Spring Data JPA/Hibernate; currently `ddl-auto: update`
- **Scheduler**: Spring `@Scheduled`, `0 0 9 * * *`, `Asia/Kolkata`
- **Existing deployment assets**: No Dockerfile, Wrangler, Pages, or Actions config

## Overview

Prepare three gated production paths while keeping the current application
behavior intact:

1. **Path A — recommended**: Cloudflare Pages for the frontend, an externally
   hosted Java 21 backend, and a durable managed MSSQL-compatible database.
2. **Path C — experimental**: Cloudflare Containers for the Java backend with
   an external database, subject to routing, wake/readiness, session, and cron
   validation.
3. **Path B — non-recommended redesign**: Cloudflare Workers/D1/Hyperdrive.
   This requires a substantial service and persistence rewrite; Java/Spring
   cannot run directly in Workers, Hyperdrive does not support SQL Server, and
   D1 requires JPA/schema redesign.

## Decision Gate — Required Before Implementation

Do not begin an implementation task until these are recorded and approved:

| Decision | Evidence required |
|---|---|
| Production domain | Exact `app.<domain>` and `api.<domain>` names |
| Backend host | External PaaS/container host **or** Cloudflare Containers |
| Database | Managed MSSQL target, tier, region, backup/restore policy |
| Existing data | Source engine, record counts/size, uptime and migration window |
| Domain strategy | Same-site subdomains or confirmed cross-site topology |

This is a reversible discovery gate. Selecting an unresolved option, creating
resources, copying data, or changing credentials is out of scope for planning.

## Target Architecture Deliverables

### Path A — Recommended low-risk route

- Pages build/output configuration for the React/Vite frontend.
- API architecture and host-neutral Java 21 runtime configuration.
- Durable managed MSSQL database with controlled schema migrations.
- Shared session storage if the backend has more than one instance.
- Exact URL, CORS, cookie, OAuth, password-reset, scheduler, and environment
  contracts.
- GitHub Actions workflows for separate frontend/backend validation and gated
  deployment; no credentials are committed.

### Path C — Feasible experiment, not the default

- Container/Docker and Wrangler/Worker routing spike design.
- Liveness/readiness probes and cold-start/wake behavior checks.
- External durable database only; never use ephemeral H2/container disk for
  production state.
- External/shared sessions and Worker Cron or another durable scheduler design.
- Reversibility criterion: retain Path A artifacts until C passes an agreed
  production-like test matrix.

### Path B — Explicitly non-recommended redesign branch

- Architecture option memo only: replace Java/Spring execution, JPA/MSSQL data
  access, session store, OAuth integration, and scheduler.
- Require separate discovery, data-model rewrite, parity inventory, and explicit
  approval before any task is executed.

## URL, CORS, Cookie, OAuth, and Reset Contract

For the intended same-site topology, use:

| Concern | Production value |
|---|---|
| Frontend | `https://app.<domain>` |
| Backend | `https://api.<domain>` |
| API base | `VITE_API_URL=https://api.<domain>/api/v1` |
| Frontend URL | `SERVIBRIEF_FRONTEND_URL=https://app.<domain>` |
| Backend URL | `SERVIBRIEF_BACKEND_URL=https://api.<domain>` |
| CORS origin | `SERVIBRIEF_ALLOWED_ORIGIN=https://app.<domain>` |
| Secure cookie | `SERVIBRIEF_COOKIE_SECURE=true` |
| Google callback | `https://api.<domain>/login/oauth2/code/google` |
| Reset URL | `https://app.<domain>/reset-password?token=...` |

Keep credentialed requests enabled. Permit only the exact configured frontend
origin and required methods/headers. Use secure, HTTP-only session cookies; for
same-site sibling subdomains prefer compatible same-site semantics. If the
decision gate selects truly cross-site domains, require `SameSite=None; Secure`,
CSRF review, and explicit browser-matrix validation. Do not broaden CORS with
wildcards. Validate proxy HTTPS forwarding before cookie behavior is accepted.

## Database and Data Safety

- Introduce Flyway or Liquibase with versioned, reviewable scripts.
- Establish a migration tool baseline for both clean and existing schemas.
- Change Hibernate from `ddl-auto: update` to validation after migrations.
- Validate startup, migration, CRUD, constraints, reset tokens, OAuth users, and
  rollback behavior against fresh H2 and MSSQL test databases.
- Production MSSQL validation is a blocker until connectivity, TLS, permissions,
  backup/restore, and schema compatibility are proven.
- Actual H2/MSSQL data assessment, copy rehearsal, cutover, and reconciliation
  remain separate approved tasks. No data is moved by this plan.

## Session Strategy

- Retain servlet-session behavior for the first iteration.
- Define session TTL, logout/invalidation, and proxy/cookie behavior.
- Require a durable shared session repository when the host can scale, restart,
  or use multiple instances; validate concurrency and failover.
- If Path C cannot provide reliable session continuity, stop and use Path A.

## Scheduler Redesign

- Externalize enabled flag, cron, and timezone; default timezone remains
  `Asia/Kolkata`.
- Make reminder processing idempotent, with persisted execution identity and a
  concurrency/distributed-lock strategy.
- Support safe retry without duplicate email or business-state side effects.
- Path A may use a single-instance scheduler or trusted external trigger.
- Path C must define a Worker Cron/authenticated trigger or another durable
  scheduler; never assume a sleeping container can run an in-process job.

## Secrets and Environment Inventory

Required configuration names:

```text
VITE_API_URL
SPRING_PROFILES_ACTIVE=mssql
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SERVIBRIEF_FRONTEND_URL
SERVIBRIEF_BACKEND_URL
SERVIBRIEF_ALLOWED_ORIGIN
SERVIBRIEF_COOKIE_SECURE=true
GOOGLE_CLIENT_ID
GOOGLE_CLIENT_SECRET
RESEND_API_KEY
SERVIBRIEF_SUPPORT_EMAIL
SERVIBRIEF_RESET_TOKEN_TTL
SERVIBRIEF_SCHEDULER_CRON
SERVIBRIEF_SCHEDULER_TIMEZONE
SERVIBRIEF_SCHEDULER_ENABLED
SERVER_PORT (optional)
```

Execution must use platform secret stores and protected CI environments.
Rotate or replace any credential only in a separately approved task. No secret
values belong in plan files, workflows, images, or source.

## Delivery and Validation Gates

Future work should produce only after the decision gate:

- Pages configuration and backend runtime/deployment descriptors.
- A Dockerfile only for the selected container-capable Path A host or Path C.
- CI jobs for frontend build/test, backend test, schema validation, image scan,
  and controlled deployment where explicitly authorized.
- Health/readiness endpoints and smoke checks for auth, reset, CORS, sessions,
  MSSQL, scheduler idempotency, and API availability.
- Local and staging rollback runbooks using artifact/config version rollback;
  schema rollback must be forward-compatible or backed by a verified backup.
- No destructive rollback, credential rotation, production data change, or
  deployment is included in this plan.

## Blockers

1. Missing five production decisions in the decision gate.
2. MSSQL runtime, TLS, schema migration, and restore behavior are unvalidated.
3. Existing data source, volume, and migration constraints are unknown.
4. No confirmed backend host/session store or scaling model.
5. Scheduler delivery semantics and duplicate-notification controls are absent.
6. No Pages/Worker/container/CI configuration exists.
7. OAuth provider callback and email reset-domain registration require owner
   confirmation outside code.

## Open Questions & Questionnaire

- [ ] What are the exact production `app` and `api` domains?
- [ ] Which backend host is selected: external PaaS/container host or
  Cloudflare Containers?
- [ ] Which managed MSSQL/compatible production database and region will be used?
- [ ] What existing data source and data size must be retained, and during what
  maintenance window?
- [ ] Will frontend and backend use sibling same-site subdomains, or is a truly
  cross-site topology required?
- [x] Production-path preference → A: Path A recommended; C experimental; B
  non-recommended redesign.
- [x] Integration/smoke validation requested → A: Include validation tasks.
- [x] Execution authorization → A: Planning only; all implementation is gated.

## Rollback Principles

- Keep Path A reversible artifacts until all Path C gates pass.
- Prefer backward-compatible schema migrations and application feature flags.
- Roll back application/config artifacts before considering database rollback.
- Restore database state only from a verified backup under separate authorization.
- Never delete H2 files, production data, old workflows, or prior deployments as
  part of modernization.
