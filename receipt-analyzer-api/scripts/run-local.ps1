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
    SPRING_PROFILES_ACTIVE = $env:SPRING_PROFILES_ACTIVE
}
$previousLocation = Get-Location
$passwordPointer = [IntPtr]::Zero
$geminiKeyPointer = [IntPtr]::Zero
$jwtSecretPointer = [IntPtr]::Zero
$securePassword = $null
$secureGeminiKey = $null
$secureJwtSecret = $null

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

    if ([string]::IsNullOrWhiteSpace($env:JWT_SECRET)) {
        if ([string]::IsNullOrWhiteSpace($env:LOCALAPPDATA)) {
            throw "LOCALAPPDATA is not available; configure JWT_SECRET in the process environment."
        }

        $localAppData = [IO.Path]::GetFullPath($env:LOCALAPPDATA)
        if ($localAppData -match '\\OneDrive(?:\\|$)' -or
            $localAppData.StartsWith($projectRoot, [StringComparison]::OrdinalIgnoreCase)) {
            throw "LOCALAPPDATA must be outside OneDrive and the repository."
        }

        $secretDirectory = Join-Path $localAppData "Receiptly"
        $secretPath = Join-Path $secretDirectory "jwt-secret.xml"
        if (Test-Path -LiteralPath $secretPath) {
            $secureJwtSecret = Import-Clixml -LiteralPath $secretPath
            if ($secureJwtSecret -isnot [System.Security.SecureString]) {
                throw "The locally protected JWT secret file is invalid."
            }
        }
        else {
            New-Item -ItemType Directory -Path $secretDirectory -Force | Out-Null
            $randomBytes = New-Object byte[] 48
            $randomGenerator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
            try {
                $randomGenerator.GetBytes($randomBytes)
                $generatedJwtSecret = [Convert]::ToBase64String($randomBytes)
                $secureJwtSecret = ConvertTo-SecureString $generatedJwtSecret -AsPlainText -Force
                $secureJwtSecret | Export-Clixml -LiteralPath $secretPath
            }
            finally {
                $randomGenerator.Dispose()
                [Array]::Clear($randomBytes, 0, $randomBytes.Length)
                $generatedJwtSecret = $null
            }
        }

        $jwtSecretPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureJwtSecret)
        $env:JWT_SECRET = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($jwtSecretPointer)
    }

    $env:DB_USERNAME = $username
    $env:DB_PASSWORD = $mysqlPassword
    $env:AI_ENABLED = "true"
    $env:GEMINI_API_KEY = $geminiApiKey
    $env:SPRING_AI_MODEL_CHAT = "google-genai"
    $env:SPRING_PROFILES_ACTIVE = "local"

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
    if ($jwtSecretPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($jwtSecretPointer)
    }
    if ($null -ne $securePassword) {
        $securePassword.Dispose()
    }
    if ($null -ne $secureGeminiKey) {
        $secureGeminiKey.Dispose()
    }
    if ($null -ne $secureJwtSecret) {
        $secureJwtSecret.Dispose()
    }
    $mysqlPassword = $null
    $geminiApiKey = $null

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
