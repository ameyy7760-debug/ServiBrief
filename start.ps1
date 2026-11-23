$ErrorActionPreference = "Stop"

if (Test-Path (Join-Path $PSScriptRoot ".env")) {
    Get-Content (Join-Path $PSScriptRoot ".env") | ForEach-Object {
        if ($_ -match '^\s*([^#][^=]*)=(.*)$') {
            $name = $Matches[1].Trim()
            $value = $Matches[2].Trim()
            [Environment]::SetEnvironmentVariable($name, $value, "Process")
        }
    }
}

Write-Host "Starting ServiBrief API..." -ForegroundColor Cyan
$api = Start-Process -FilePath "mvn" -ArgumentList "spring-boot:run" -WorkingDirectory (Join-Path $PSScriptRoot "backend") -PassThru

try {
    Start-Sleep -Seconds 4
    Push-Location (Join-Path $PSScriptRoot "frontend")
    if ($env:SERVER_PORT) {
        $env:VITE_API_URL = "http://localhost:$($env:SERVER_PORT)/api/v1"
    }
    npm run dev
} finally {
    Pop-Location
    if (!$api.HasExited) {
        Stop-Process -Id $api.Id
    }
}
