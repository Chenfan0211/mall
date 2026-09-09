$ErrorActionPreference = "Stop"
$repoRoot = Resolve-Path (Join-Path $PSScriptRoot "../..")
$outputDir = Join-Path $repoRoot "target/openapi-profile-test"

if (Test-Path -LiteralPath $outputDir) {
    Remove-Item -LiteralPath $outputDir -Recurse -Force
}
New-Item -ItemType Directory -Path $outputDir | Out-Null

try {
    foreach ($profile in @("prod", "sandbox", "test")) {
        $relativeOutput = "target/openapi-profile-test/mall-openapi-$profile.json"
        & (Join-Path $PSScriptRoot "generate-openapi.ps1") -Profile $profile -OutputPath $relativeOutput
        if (-not (Test-Path -LiteralPath (Join-Path $repoRoot $relativeOutput))) {
            throw "OpenAPI generation did not create output for profile: $profile"
        }
    }

    function Read-Paths([string]$profile) {
        $file = Join-Path $outputDir "mall-openapi-$profile.json"
        $doc = Get-Content -LiteralPath $file -Raw -Encoding UTF8 | ConvertFrom-Json
        return @($doc.paths.PSObject.Properties.Name)
    }

    function Require-Path([string[]]$paths, [string]$path, [string]$profile) {
        if ($paths -notcontains $path) {
            throw "$profile OpenAPI is missing required path: $path"
        }
    }

    function Reject-Path([string[]]$paths, [string]$path, [string]$profile) {
        if ($paths -contains $path) {
            throw "$profile OpenAPI exposes forbidden path: $path"
        }
    }

    $prodPaths = Read-Paths "prod"
    Require-Path $prodPaths "/api/payment/wechat/transactions/notify" "prod"
    Require-Path $prodPaths "/api/payment/wechat/refunds/notify" "prod"
    Reject-Path $prodPaths "/api/user/orders/{orderId}/payments/{payNo}/sandbox-confirm" "prod"
    Reject-Path $prodPaths "/api/payment/wechat/prepay" "prod"
    Reject-Path $prodPaths "/api/payment/trades/callback" "prod"
    Reject-Path $prodPaths "/api/payment/refunds/{id}/execute" "prod"

    $sandboxPaths = Read-Paths "sandbox"
    Require-Path $sandboxPaths "/api/user/orders/{orderId}/payments/{payNo}/sandbox-confirm" "sandbox"
    Require-Path $sandboxPaths "/api/station/capabilities" "sandbox"
    Reject-Path $sandboxPaths "/api/payment/wechat/transactions/notify" "sandbox"
    Reject-Path $sandboxPaths "/api/payment/wechat/refunds/notify" "sandbox"
    Reject-Path $sandboxPaths "/api/payment/wechat/prepay" "sandbox"
    Reject-Path $sandboxPaths "/api/payment/trades/callback" "sandbox"
    Reject-Path $sandboxPaths "/api/payment/refunds/{id}/execute" "sandbox"

    $testPaths = Read-Paths "test"
    Require-Path $testPaths "/api/payment/wechat/prepay" "test"
    Require-Path $testPaths "/api/payment/trades/callback" "test"
    Require-Path $testPaths "/api/payment/refunds/{id}/execute" "test"
    Reject-Path $testPaths "/api/user/orders/{orderId}/payments/{payNo}/sandbox-confirm" "test"
    Reject-Path $testPaths "/api/payment/wechat/transactions/notify" "test"
    Reject-Path $testPaths "/api/payment/wechat/refunds/notify" "test"

    Write-Host "OpenAPI profile isolation passed"
} finally {
    if (Test-Path -LiteralPath $outputDir) {
        Remove-Item -LiteralPath $outputDir -Recurse -Force
    }
}
