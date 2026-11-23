# ServiBrief API

Java 21 Spring Boot modular-monolith MVP for ServiBrief.

## Run locally

```powershell
cd backend
mvn spring-boot:run
```

H2 is used by default and persists under `backend/data`. Demo login:

- Email: `admin@servibrief.com`
- Password: `password`

The frontend may use HTTP Basic on every request or `POST /api/v1/auth/login`, then continue with its Basic credentials.

New businesses can register at `POST /api/v1/auth/register`. Google OAuth is enabled when `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` are configured; register `${SERVIBRIEF_BACKEND_URL}/login/oauth2/code/google` as an authorized redirect URI.

```powershell
curl.exe -u admin@servibrief.com:password http://localhost:8080/api/v1/auth/me
curl.exe -u admin@servibrief.com:password http://localhost:8080/api/v1/dashboard/summary
```

## Microsoft SQL Server

Run with `--spring.profiles.active=mssql` and configure:

- `SPRING_DATASOURCE_URL` (for example `jdbc:sqlserver://localhost:1433;databaseName=servibrief;encrypt=true;trustServerCertificate=true`)
- `SPRING_DATASOURCE_USERNAME` (default `sa`)
- `SPRING_DATASOURCE_PASSWORD` (required for SQL Server)

For a local SQL Server container, run `.\init-mssql.ps1` from the repository root. The script starts SQL Server and creates the `servibrief` database.

## Main resources

`/api/v1/customers`, `/catalogue` (also `/service-templates`), `/quotations`, `/jobs`,
`/service-reports`, `/invoices`, `/payments`, `/equipment`, `/reminders`,
`/recurring-plans`, `/team` (also `/team-members`), `/subscriptions/plans`, and
`/subscriptions` support tenant-scoped listing and standard create/update/delete
operations.

Customer detail includes its timeline at `/api/v1/customers/{id}`. Convert a
quotation with `POST /api/v1/quotations/{id}/convert`.

Frontend integration endpoints also include `/subscription` for the current
subscription, `/settings`, `/branding`, `/reports`, `/reports/company`, and the
read-only `/activity` audit feed.

Run tests with `mvn test`.
