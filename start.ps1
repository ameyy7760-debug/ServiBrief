$ErrorActionPreference = "Stop"

Write-Host "Starting ServiBrief API..." -ForegroundColor Cyan
$api = Start-Process -FilePath "mvn" -ArgumentList "spring-boot:run" -WorkingDirectory (Join-Path $PSScriptRoot "backend") -PassThru

try {
    Start-Sleep -Seconds 4
    Push-Location (Join-Path $PSScriptRoot "frontend")
    npm run dev
} finally {
    Pop-Location
    if (!$api.HasExited) {
        Stop-Process -Id $api.Id
    }
}
