#requires -Version 5.1

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$mavenWrapper = Join-Path $projectRoot "mvnw.cmd"

if (-not (Test-Path $mavenWrapper)) {
    throw "Maven wrapper was not found at '$mavenWrapper'."
}

Push-Location $projectRoot
try {
    & $mavenWrapper test
    if ($LASTEXITCODE -ne 0) {
        throw "Maven tests failed with exit code $LASTEXITCODE."
    }
}
finally {
    Pop-Location
}
