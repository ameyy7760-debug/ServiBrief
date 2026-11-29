$ErrorActionPreference = "Stop"

$password = $env:MSSQL_SA_PASSWORD
if ([string]::IsNullOrWhiteSpace($password)) {
    throw "Set a strong MSSQL_SA_PASSWORD environment variable before starting SQL Server."
}

docker compose up -d mssql

Write-Host "Waiting for SQL Server to accept connections..." -ForegroundColor Cyan
$ready = $false
for ($attempt = 1; $attempt -le 30; $attempt++) {
    docker compose exec -T mssql /opt/mssql-tools18/bin/sqlcmd `
        -S localhost -U sa -P $password -C -Q "SELECT 1" *> $null
    if ($LASTEXITCODE -eq 0) {
        $ready = $true
        break
    }
    Start-Sleep -Seconds 2
}

if (!$ready) {
    throw "SQL Server did not become ready within 60 seconds."
}

docker compose exec -T mssql /opt/mssql-tools18/bin/sqlcmd `
    -S localhost -U sa -P $password -C `
    -Q "IF DB_ID(N'servibrief') IS NULL CREATE DATABASE [servibrief];"

Write-Host "SQL Server is ready. Database 'servibrief' is available." -ForegroundColor Green
