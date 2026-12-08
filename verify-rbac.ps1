param(
    [ValidateRange(1, 65535)][int]$Port = 8080,
    [int]$TimeoutSeconds = 90
)

$ErrorActionPreference = 'Stop'
$base = "http://127.0.0.1:$Port"
$admin = @{ email = 'admin@tp5.local'; password = 'admin123' } | ConvertTo-Json
$user = @{ email = 'user@tp5.local'; password = 'user123' } | ConvertTo-Json
$deadline = (Get-Date).AddSeconds($TimeoutSeconds)

function Get-Login($body) {
    Invoke-RestMethod "$base/auth/login" -Method Post -ContentType 'application/json' -Body $body -TimeoutSec 5
}

function Assert-GetStatus($path, $token, $expected) {
    $headers = @{ Authorization = "Bearer $token" }
    try {
        $response = Invoke-WebRequest "$base$path" -Headers $headers -UseBasicParsing -TimeoutSec 5
        $status = [int]$response.StatusCode
    } catch {
        if (-not $_.Exception.Response) { throw }
        $status = [int]$_.Exception.Response.StatusCode
    }
    if ($status -ne $expected) { throw "GET $path returned $status. Expected $expected." }
    if ($status -eq 200) { return $response }
}

do {
    try {
        $adminLogin = Get-Login $admin
        $userLogin = Get-Login $user
        break
    } catch {
        if ((Get-Date) -ge $deadline) { throw }
        Start-Sleep -Seconds 2
    }
} while ($true)

if ($adminLogin.role -ne 'ADMIN' -or $userLogin.role -ne 'USER') {
    throw 'Unexpected roles for the demo accounts.'
}

$userList = Assert-GetStatus '/user/all' $adminLogin.accessToken 200
$users = ConvertFrom-Json -InputObject $userList.Content
if ($users.Count -lt 2 -or ($users | Where-Object { $_.PSObject.Properties.Name -contains 'password' })) {
    throw 'Unexpected user list or password field in the response.'
}
Assert-GetStatus '/user/all' $userLogin.accessToken 403
Assert-GetStatus "/user/$($userLogin.userId)" $userLogin.accessToken 200 | Out-Null
Assert-GetStatus "/user/$($adminLogin.userId)" $userLogin.accessToken 403
Assert-GetStatus '/location/all' $adminLogin.accessToken 200 | Out-Null
Assert-GetStatus '/location/all' $userLogin.accessToken 403
Write-Output 'Login, role permissions and resource ownership verified.'
