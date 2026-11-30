# ServiBrief

ServiBrief is a responsive service-operations SaaS for independent technicians and growing service businesses. It connects customers, quotations, jobs, service reports, invoices, payments, equipment, reminders, recurring plans, and team operations in one workspace.

## Product name

The product name is **ServiBrief**.

## Project layout

- `frontend/` - React, TypeScript, Vite, and Tailwind CSS web application
- `backend/` - Java 21, Spring Boot, Spring Security, and JPA REST API
- `docs/` - PRD-derived engineering guidance

## Local development

Requirements: Java 21, Maven 3.9+, Node.js 20+, and npm 10+.

Start the API:

```powershell
cd backend
mvn spring-boot:run
```

Start the web app in a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` and register a local account. Demo data is disabled by default.
The packaged Vite development and preview scripts bind to `127.0.0.1`; override the host
explicitly on the command line only when a trusted, external development connection is required.

For an opt-in local demo, supply non-production credentials through environment variables:

```powershell
$env:SPRING_PROFILES_ACTIVE = "demo"
$env:SERVIBRIEF_DEMO_ENABLED = "true"
$env:SERVIBRIEF_DEMO_EMAIL = "<local-demo-email>"
$env:SERVIBRIEF_DEMO_PASSWORD = "<strong-local-demo-password>"
```

The development profile uses file-backed H2 at `./data/servibrief`. Microsoft SQL Server is used by setting `SPRING_PROFILES_ACTIVE=mssql` and externally supplied `SPRING_DATASOURCE_*` variables. Copy `.env.example` to `.env` only for local use; never commit `.env` or OAuth secret files.

## Password-reset email

Forgot/reset password is public and works for active OWNER, ADMIN, and EMPLOYEE accounts.
Set `RESEND_API_KEY`, `SERVIBRIEF_SUPPORT_EMAIL`, and the public HTTPS
`SERVIBRIEF_FRONTEND_URL` in the protected runtime environment. The ServiBrief domain
and sender must be verified in Resend; local automated tests use a fake sender and never
contact the provider. See [deployment guidance](Docs/DEPLOYMENT.md).

## Google sign-in

To enable **Continue with Google**, create a Google OAuth 2.0 Web client and register this local redirect URI:

`http://localhost:8080/login/oauth2/code/google`

Then set `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, and `SERVIBRIEF_BACKEND_URL` before starting the API. The configured frontend origin must match `SERVIBRIEF_FRONTEND_URL`. Email/password registration works without Google configuration.

## Checks

```powershell
cd backend
mvn test

cd ../frontend
npm run build
```

## Product and engineering docs

- [Product requirements](ServiBrief_PRD_with_Max_Plan.md)
- [Architecture](Docs/ARCHITECTURE.md)
- [Database](Docs/DATABASE.md)
- [Design system](Docs/DESIGN_SYSTEM.md)
- [Security](Docs/SECURITY.md)
- [Testing](Docs/TESTING.md)
- [Cloudflare production runbook](Docs/CLOUDFLARE_PRODUCTION_RUNBOOK.md)
