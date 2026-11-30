# ServiBrief local and production setup

## Local development

The default Spring profile uses file-backed H2, while the frontend Vite server proxies `/api` to port 8080. No external infrastructure is required.

```powershell
.\start.ps1
```

If frontend dependencies are not installed yet:

```powershell
cd frontend
npm install
cd ..
.\start.ps1
```

## Microsoft SQL Server

Start SQL Server and create the application database:

```powershell
$env:MSSQL_SA_PASSWORD = "<strong-local-only-secret>"
.\init-mssql.ps1
```

Start the API with:

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "mssql"
$env:SPRING_DATASOURCE_URL = "jdbc:sqlserver://localhost:1433;databaseName=servibrief;encrypt=true;trustServerCertificate=true"
$env:SPRING_DATASOURCE_USERNAME = "<database-user>"
$env:SPRING_DATASOURCE_PASSWORD = "<database-password>"
mvn spring-boot:run
```

The MSSQL profile uses the reviewed Flyway V1 migration and Hibernate validation.
It is intentionally non-destructive and accepts only a new/empty Flyway database;
it will not silently baseline an untracked production schema.

## Production configuration

At minimum, configure:

- `SERVIBRIEF_ALLOWED_ORIGIN` with the exact frontend HTTPS origin
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`
- `RESEND_API_KEY` and `SERVIBRIEF_SUPPORT_EMAIL` for password-reset delivery
- `SERVIBRIEF_FRONTEND_URL` as the public HTTPS frontend origin (used to build reset links)
- `SERVIBRIEF_RESET_TOKEN_TTL=PT15M` (the default is 15 minutes)
- managed secret storage for database, OAuth, Resend, object storage, and future billing integrations
- TLS termination, database backups, private object storage, email delivery monitoring, and structured logs

Demo seeding is disabled unless the `demo` profile and `SERVIBRIEF_DEMO_ENABLED=true` are explicitly enabled with externally supplied credentials. Never enable it in production.

## Resend password-reset email

Create a Resend API key, restrict it to the deployment environment, and set
`RESEND_API_KEY`. Verify `servibrief.com` in Resend and configure
`SERVIBRIEF_SUPPORT_EMAIL=ServiBrief Support <support@servibrief.com>` (or another
address on a verified domain). Unverified domains are rejected or restricted by Resend.
Use an HTTPS `SERVIBRIEF_FRONTEND_URL`; never point production reset links at localhost.

The committed `.env.example` contains blank placeholders. `.env`, provider exports, and
`RESEND_API_KEY.txt` are ignored. `start.ps1` loads local values without printing them.
Spring also accepts the lowercase `resend_api_key` process variable for compatibility.

Automated backend tests replace the mail sender and never contact Resend. Browser tests
mock the public reset API. A manual production smoke test must be deliberately performed
with a controlled test account; do not trigger reset mail for arbitrary users during release
validation.

## Cloudflare production path

The approved production path is Cloudflare Pages + an externally hosted always-on
Java 21 container + managed Microsoft SQL Server. See
[CLOUDFLARE_PRODUCTION_RUNBOOK.md](CLOUDFLARE_PRODUCTION_RUNBOOK.md) for the
immutable image, Pages, DNS, secret, Flyway, session, scheduler, deployment-gate,
verification, and rollback procedures.
