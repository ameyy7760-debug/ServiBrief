$ErrorActionPreference = "Stop"

function Import-ServiBriefEnvironmentFile {
    param([string]$Path)
    if (!(Test-Path $Path)) { return }
    Get-Content $Path | ForEach-Object {
        if ($_ -match '^\s*([^#][^=]*)=(.*)$') {
            $name = $Matches[1].Trim()
            $value = $Matches[2].Trim()
            if (![string]::IsNullOrWhiteSpace($name)) {
                [Environment]::SetEnvironmentVariable($name, $value, "Process")
            }
        }
    }
}

Import-ServiBriefEnvironmentFile (Join-Path $PSScriptRoot ".env")
# Compatibility for the existing protected local credential export. This file is ignored by git.
Import-ServiBriefEnvironmentFile (Join-Path $PSScriptRoot "RESEND_API_KEY.txt")

Write-Host "Starting ServiBrief API..." -ForegroundColor Cyan
$api = Start-Process -FilePath "mvn" -ArgumentList "spring-boot:run" -WorkingDirectory (Join-Path $PSScriptRoot "backend") -PassThru

try {
    Start-Sleep -Seconds 4
    Push-Location (Join-Path $PSScriptRoot "frontend")
    if ($env:SERVER_PORT) {
        if (-not $env:SERVIBRIEF_BACKEND_URL) {
            $env:SERVIBRIEF_BACKEND_URL = "http://localhost:$($env:SERVER_PORT)"
        }
        $env:VITE_API_URL = "http://localhost:$($env:SERVER_PORT)/api/v1"
    }
    npm run dev
} finally {
    Pop-Location
    if (!$api.HasExited) {
        Stop-Process -Id $api.Id
    }
}
