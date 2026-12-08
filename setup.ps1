$ErrorActionPreference = 'Stop'
$random = [System.Security.Cryptography.RandomNumberGenerator]::Create()

function New-LabSecret {
    $bytes = New-Object byte[] 32
    $random.GetBytes($bytes)
    [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
}

try {
    foreach ($version in @('v1-implicit-trust', 'v2-zero-trust')) {
        $root = Join-Path $PSScriptRoot $version
        $envFile = Join-Path $root '.env'
        if (-not (Test-Path -LiteralPath $envFile)) {
            "JWT_SECRET=$(New-LabSecret)" | Set-Content -LiteralPath $envFile -Encoding ascii
        }
        $secrets = Join-Path $root 'MS-User/secrets'
        New-Item -ItemType Directory -Force -Path $secrets | Out-Null
        $userFile = Join-Path $secrets 'db_user_user'
        $passwordFile = Join-Path $secrets 'db_user_password'
        if (-not (Test-Path -LiteralPath $userFile)) {
            [IO.File]::WriteAllText($userFile, 'rbac_lab')
        }
        if (-not (Test-Path -LiteralPath $passwordFile)) {
            [IO.File]::WriteAllText($passwordFile, (New-LabSecret))
        }
    }
} finally {
    $random.Dispose()
}
