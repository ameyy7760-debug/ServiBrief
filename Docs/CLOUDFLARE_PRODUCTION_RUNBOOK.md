# Cloudflare Pages production runbook

## Approved topology

- Cloudflare Pages serves the Vite SPA at `https://app.<domain>`.
- A generic, always-on OCI/container host runs the Java 21 Spring Boot API at
  `https://api.<domain>`. Do not select a scale-to-zero tier: durable sessions and
  the in-process distributed scheduler require an available instance.
- A managed Microsoft SQL Server-compatible service hosts a new, empty production
  database. The repository does not copy or migrate the development H2 data.
- The backend image is `ghcr.io/<owner>/servibrief-api:<git-sha>`.

## External prerequisites

The code does not provision these resources or contain credentials:

1. Create the Pages project, custom `app.<domain>` hostname, TLS, and DNS records.
2. Create the managed SQL Server database, least-privilege login, firewall/private
   network path, automated backups, point-in-time recovery, and TLS certificate
   trust. Test restore before accepting production traffic.
3. Create an always-on container service/reverse proxy that supports Java 21
   containers, an inbound `PORT`, health checks, forwarded HTTPS headers, and
   outbound access to SQL Server, Google OAuth, and Resend.
4. Create `api.<domain>` DNS/TLS and configure the OAuth callback
   `https://api.<domain>/login/oauth2/code/google`.
5. Verify the sender domain and production reset delivery in Resend.

## First database initialization

The MSSQL profile enables Flyway, sets `spring.flyway.clean-disabled=true`, and
sets Hibernate to `validate`. For a new database:

1. Supply `SPRING_DATASOURCE_*` through the host's secret store.
2. Confirm the login can create/alter its database objects.
3. Start one backend instance. Flyway executes
   `db/migration/mssql/V1__baseline_schema.sql` transactionally/non-destructively.
4. Confirm the Flyway history contains version 1 and the readiness endpoint is 200.
5. Scale only after the first instance is ready. Session continuity and the
   scheduler lease use the database.

`baseline-on-migrate` is false for MSSQL. A non-empty database without Flyway
history intentionally fails rather than assuming that schema. Existing-data
assessment, copy, reconciliation, and cutover require a separate approved plan.
Never use `flyway clean` in production.

## Backend environment

Copy `.env.production.example` to a protected host-local `.env.production` and
replace blanks. The compose file references the file but never copies it into
the image. Supply secrets directly from the platform secret store where possible.

Required public values:

- `SERVIBRIEF_FRONTEND_URL=https://app.<domain>`
- `SERVIBRIEF_BACKEND_URL=https://api.<domain>`
- `SERVIBRIEF_ALLOWED_ORIGIN=https://app.<domain>`
- `SERVIBRIEF_COOKIE_SECURE=true`
- `SERVIBRIEF_COOKIE_SAME_SITE=lax`

Required secrets: SQL username/password, `GOOGLE_CLIENT_ID`,
`GOOGLE_CLIENT_SECRET`, and `RESEND_API_KEY`.

The proxy must preserve `X-Forwarded-Proto=https`. The API trusts forwarded
headers so secure-cookie and OAuth URL behavior follows the external request.
CORS is restricted to the one configured Pages origin; wildcard origins and
credentialed wildcard access are not supported.

The state-changing JSON API relies on same-site `SameSite=Lax` session cookies,
exact-origin CORS, HTTPS, and JSON-only request bodies instead of a separate
CSRF token. This is valid for the approved `app.<domain>` / `api.<domain>`
sibling-domain topology. If the two origins become truly cross-site, switch to
`SameSite=None; Secure`, add a CSRF token contract to the SPA, and repeat the
browser security matrix before deployment.

## Sessions, scheduling, and scale

Spring Session JDBC stores serialized servlet sessions in `SPRING_SESSION` and
`SPRING_SESSION_ATTRIBUTES`. Logout and expiry are shared by every backend
instance. Preserve session-table backups with the main database.

The notification scheduler uses `scheduler_locks` for a database-backed lease and
the existing `(business_id, reminder_id, days_before, scheduled_for)` uniqueness
constraint for idempotency. Only one instance runs a locked interval; lease
expiry permits recovery after a crashed owner. Keep all instances on the same
database and configure the same cron/timezone. Disable the scheduler with
`SERVIBRIEF_SCHEDULER_ENABLED=false` if a trusted external trigger is adopted.

## Cloudflare Pages

Vite build settings:

- Root/working directory: repository root for GitHub Actions, or `frontend` for a
  direct Pages build.
- Build command: `npm ci && npm run build`
- Output: `frontend/dist` from the repository root, or `dist` from `frontend`.
- Build variable: `VITE_API_URL=https://api.<domain>/api/v1`

`wrangler.jsonc` configures Cloudflare static assets with
`not_found_handling: "single-page-application"` for the React Router fallback.
Do not add a catch-all `_redirects` rule; Wrangler treats it as an infinite
redirect when uploading Worker assets.
`frontend/public/_headers` supplies basic production browser headers. The
`wrangler.jsonc` file records direct-upload output configuration; it performs no
deployment by itself.

## GitHub Actions gates

Both workflows verify changes by default. Deployment requires a protected
`production` environment and an explicit workflow dispatch:

- Backend publish requires input `publish=true` and repository variable
  `ENABLE_GHCR_PUBLISH=true`.
- Pages deployment requires input `deploy=true`, repository variable
  `ENABLE_CLOUDFLARE_PAGES_DEPLOY=true`, secret `CLOUDFLARE_API_TOKEN`,
  secret `CLOUDFLARE_ACCOUNT_ID`, and variable `CLOUDFLARE_PAGES_PROJECT`.
- Cloudflare also needs `PRODUCTION_VITE_API_URL` as a repository/environment
  variable before a production build. Push/PR runs remain build-only and use the
  same-origin `/api/v1` fallback.

The backend workflow uses the scoped `GITHUB_TOKEN` for GHCR only in its gated
publish job. No personal token or deployment credential is committed.

An always-on host pulling a private GHCR package needs its own read-scoped
package credential configured in the host secret store; do not place that token
in this repository or compose file.

## Release checks

1. Verify `frontend` lint/build and backend `mvn test`.
2. Inspect the workflow artifact and image tag/digest; do not use mutable `latest`
   for rollback.
3. Check `/actuator/health/readiness`, API login/logout, one credentialed
   browser session, CORS, OAuth (if enabled), and password reset with a controlled
   test account.
4. Restart/replace one backend instance and verify the browser remains
   authenticated through the shared session store.
5. Invoke/observe one scheduled interval and verify no duplicate notifications.
6. Confirm SQL backups, logs, Prometheus scraping, and external uptime alerts.

## Rollback

Rollback application and configuration first:

- Pages: restore the previous Cloudflare Pages deployment.
- Backend: pin the generic host to the previous immutable GHCR digest and restart.
- Verify health, sessions, CORS, OAuth, reset links, and scheduler metrics.

Do not attempt a destructive Flyway rollback. V1 uses forward-only schema creation
without data deletion. If a future database migration is faulty, restore the
database only from a verified backup under separate authorization and an agreed
recovery point.
