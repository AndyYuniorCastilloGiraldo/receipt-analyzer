#requires -Version 5.1

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$mavenWrapper = Join-Path $projectRoot "mvnw.cmd"

if (-not (Test-Path $mavenWrapper)) {
    throw "Maven wrapper was not found at '$mavenWrapper'."
}

$previousEnvironment = @{
    DB_USERNAME = $env:DB_USERNAME
    DB_PASSWORD = $env:DB_PASSWORD
    JWT_SECRET = $env:JWT_SECRET
    AI_ENABLED = $env:AI_ENABLED
    GEMINI_API_KEY = $env:GEMINI_API_KEY
    SPRING_AI_MODEL_CHAT = $env:SPRING_AI_MODEL_CHAT
}
$previousLocation = Get-Location
$passwordPointer = [IntPtr]::Zero
$geminiKeyPointer = [IntPtr]::Zero
$securePassword = $null
$secureGeminiKey = $null

try {
    $username = Read-Host "MySQL username [root]"
    if ([string]::IsNullOrWhiteSpace($username)) {
        $username = "root"
    }

    $securePassword = Read-Host "MySQL password" -AsSecureString
    $passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
    $mysqlPassword = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)

    $secureGeminiKey = Read-Host "Gemini API key" -AsSecureString
    if ($secureGeminiKey.Length -eq 0) {
        throw "A Gemini API key is required to enable receipt analysis."
    }
    $geminiKeyPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureGeminiKey)
    $geminiApiKey = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($geminiKeyPointer)

    $randomBytes = New-Object byte[] 48
    $randomGenerator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $randomGenerator.GetBytes($randomBytes)
        $jwtSecret = [Convert]::ToBase64String($randomBytes)
    }
    finally {
        $randomGenerator.Dispose()
        [Array]::Clear($randomBytes, 0, $randomBytes.Length)
    }

    $env:DB_USERNAME = $username
    $env:DB_PASSWORD = $mysqlPassword
    $env:JWT_SECRET = $jwtSecret
    $env:AI_ENABLED = "true"
    $env:GEMINI_API_KEY = $geminiApiKey
    $env:SPRING_AI_MODEL_CHAT = "google-genai"

    Set-Location $projectRoot
    Write-Host "Starting API with local MySQL and Gemini configuration..."
    Write-Host "Ensure MySQL is running and database 'receipt_analyzer' exists."
    & $mavenWrapper spring-boot:run
    if ($LASTEXITCODE -ne 0) {
        throw "Spring Boot exited with code $LASTEXITCODE."
    }
}
finally {
    if ($passwordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    }
    if ($geminiKeyPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($geminiKeyPointer)
    }
    if ($null -ne $securePassword) {
        $securePassword.Dispose()
    }
    if ($null -ne $secureGeminiKey) {
        $secureGeminiKey.Dispose()
    }
    $mysqlPassword = $null
    $geminiApiKey = $null
    $jwtSecret = $null

    foreach ($name in $previousEnvironment.Keys) {
        $previousValue = $previousEnvironment[$name]
        if ($null -eq $previousValue) {
            Remove-Item "Env:$name" -ErrorAction SilentlyContinue
        }
        else {
            Set-Item "Env:$name" $previousValue
        }
    }
    Set-Location $previousLocation
}
