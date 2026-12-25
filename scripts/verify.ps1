$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$jdk21 = 'C:\Program Files\Java\jdk-21'
if (Test-Path -LiteralPath $jdk21) {
    $env:JAVA_HOME = $jdk21
}

Push-Location -LiteralPath (Join-Path $projectRoot 'meta-cycle-backend')
try {
    & mvn -q test
    if ($LASTEXITCODE -ne 0) {
        throw "Backend tests failed with exit code $LASTEXITCODE"
    }
} finally {
    Pop-Location
}

Push-Location -LiteralPath (Join-Path $projectRoot 'meta-cycle-frontend')
try {
    & npm test
    if ($LASTEXITCODE -ne 0) {
        throw "Frontend tests failed with exit code $LASTEXITCODE"
    }
    & npm run build
    if ($LASTEXITCODE -ne 0) {
        throw "Frontend build failed with exit code $LASTEXITCODE"
    }
} finally {
    Pop-Location
}

Write-Host 'All meta-cycle checks passed.'
