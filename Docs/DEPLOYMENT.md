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
.\init-mssql.ps1
```

Start the API with:

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "mssql"
$env:SPRING_DATASOURCE_URL = "jdbc:sqlserver://localhost:1433;databaseName=servibrief;encrypt=true;trustServerCertificate=true"
$env:SPRING_DATASOURCE_USERNAME = "sa"
$env:SPRING_DATASOURCE_PASSWORD = "ServiBrief!2026"
mvn spring-boot:run
```

For development and initial setup the MSSQL profile uses Hibernate schema updates; production deployments should use reviewed, version-controlled migrations rather than automatic schema changes.

## Production configuration

At minimum, configure:

- `SERVIBRIEF_ALLOWED_ORIGIN` with the exact frontend HTTPS origin
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`
- managed secret storage for demo credentials, SMTP, object storage, and future billing integrations
- TLS termination, database backups, private object storage, email delivery monitoring, and structured logs

The checked-in demo account is for local development only and must be disabled or replaced before a production deployment.
