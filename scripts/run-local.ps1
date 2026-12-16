# Starts DevConnect locally with one command:
#   .\scripts\run-local.ps1
#
# DB_USERNAME and DB_URL default to the values in application.properties.
# DB_PASSWORD is taken from the environment when already set; otherwise it is
# prompted with hidden input so the password never has to be typed in plain
# text or committed.
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $repoRoot

if ([string]::IsNullOrWhiteSpace($env:DB_USERNAME)) { $env:DB_USERNAME = 'devconnect_a' }
if ([string]::IsNullOrWhiteSpace($env:DB_URL)) { $env:DB_URL = 'jdbc:postgresql://localhost:5432/devconnecta' }

if ([string]::IsNullOrWhiteSpace($env:DB_PASSWORD)) {
    $secure = Read-Host "DB_PASSWORD for $($env:DB_USERNAME)" -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
    if ([string]::IsNullOrWhiteSpace($plain)) {
        Write-Error 'DB_PASSWORD is required. Set $env:DB_PASSWORD first or enter it at the prompt.'
        exit 1
    }
    $env:DB_PASSWORD = $plain
}

Write-Host "Starting DevConnect on http://localhost:8080 (DB: $($env:DB_URL), user: $($env:DB_USERNAME))"
Write-Host 'Press Ctrl+C to stop.'
& "$repoRoot\mvnw.cmd" spring-boot:run
exit $LASTEXITCODE
